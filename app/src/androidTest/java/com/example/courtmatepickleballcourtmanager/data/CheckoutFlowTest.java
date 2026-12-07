package com.example.courtmatepickleballcourtmanager.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.courtmatepickleballcourtmanager.model.Booking;
import com.example.courtmatepickleballcourtmanager.model.Court;
import com.example.courtmatepickleballcourtmanager.model.CourtSession;
import com.example.courtmatepickleballcourtmanager.model.Payment;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class CheckoutFlowTest {
    private static final String DATE = "2030-04-15";
    private static final String END = DATE + " 13:00";
    private static final String PAID_AT = DATE + " 13:01";
    private static final int COURT_FEE = 100_000;
    private DatabaseHelper db;
    private int courtId;
    private int bookingId;
    private int sessionId;

    @Before
    public void setUp() {
        db = new DatabaseHelper(InstrumentationRegistry.getInstrumentation().getTargetContext(), null);
        courtId = Math.toIntExact(db.insertCourt(new Court(0, "QA court", COURT_FEE,
                Court.STATUS_ACTIVE)));
        assertTrue(courtId > 0);
        Booking booking = new Booking();
        booking.setCourtId(courtId);
        booking.setDate(DATE);
        booking.setStartTime("12:00");
        booking.setEndTime("13:00");
        booking.setCustomerName("QA Booked Customer");
        booking.setCustomerPhone("0901112233");
        bookingId = Math.toIntExact(db.insertBooking(booking));
        assertTrue(bookingId > 0);
        assertTrue(isBookingStartable());
        sessionId = Math.toIntExact(db.startBookingSession(bookingId));
        assertTrue(sessionId > 0);
    }

    @After
    public void close() {
        if (db != null) db.close();
    }

    @Test
    public void cashCheckoutClosesSessionAndPreventsDuplicatePaymentOrBooking() {
        assertEquals(COURT_FEE, db.previewSessionTotal(sessionId, END));
        assertEquals(1, checkout(CourtSession.METHOD_CASH, null, COURT_FEE));
        assertPaid(CourtSession.METHOD_CASH, null, COURT_FEE);
        assertEquals(DatabaseHelper.ERROR_INVALID,
                checkout(CourtSession.METHOD_CASH, null, COURT_FEE));
        assertEquals(1, db.getPaymentsFor(Payment.TARGET_SESSION, sessionId).size());
        assertFalse(isBookingStartable());
        assertEquals(DatabaseHelper.ERROR_BOOKING_ALREADY_PAID, db.startBookingSession(bookingId));
        assertNotNull(db.getBooking(bookingId)); // Booking history is preserved.
    }

    @Test
    public void staleInternalQrCannotRecordPaymentUntilNewTotalIsConfirmed() {
        int original = db.previewSessionTotal(sessionId, END);
        assertEquals(1, db.applySessionDiscount(sessionId, null, null, 10_000, 0));
        String staleQr = "COURTMATE|SESSION=" + sessionId + "|AMOUNT=" + original;
        assertEquals(DatabaseHelper.ERROR_CHECKOUT_AMOUNT_CHANGED,
                checkout(CourtSession.METHOD_QR, staleQr, original));
        assertStillUnpaid();
        int updated = db.previewSessionTotal(sessionId, END);
        assertEquals(90_000, updated);
        String updatedQr = "COURTMATE|SESSION=" + sessionId + "|AMOUNT=" + updated;
        assertEquals(1, checkout(CourtSession.METHOD_QR, updatedQr, updated));
        assertPaid(CourtSession.METHOD_QR, updatedQr, updated);
    }

    @Test
    public void ledgerInsertFailureRollsBackFinishedAndPaidStates() {
        db.getWritableDatabase().execSQL("CREATE TEMP TRIGGER test_reject_checkout "
                + "BEFORE INSERT ON thanh_toan BEGIN SELECT RAISE(ABORT, 'test'); END");
        assertEquals(DatabaseHelper.ERROR, checkout(CourtSession.METHOD_CASH, null, COURT_FEE));
        assertStillUnpaid();
    }

    private int checkout(String method, String transactionId, int total) {
        return db.completeSessionPayment(sessionId, END, method, transactionId, PAID_AT, total);
    }

    private boolean isBookingStartable() {
        return db.getStartableBookings(DATE, courtId).stream().anyMatch(b -> b.getId() == bookingId);
    }

    private void assertStillUnpaid() {
        CourtSession session = db.getSession(sessionId);
        assertEquals(CourtSession.STATUS_PLAYING, session.status);
        assertEquals(CourtSession.PAYMENT_UNPAID, session.paymentStatus);
        assertTrue(db.getPaymentsFor(Payment.TARGET_SESSION, sessionId).isEmpty());
    }

    private void assertPaid(String method, String transactionId, int total) {
        CourtSession session = db.getSession(sessionId);
        assertEquals(CourtSession.STATUS_FINISHED, session.status);
        assertEquals(CourtSession.PAYMENT_PAID, session.paymentStatus);
        assertEquals(total, session.total);
        assertNotNull(session.invoiceNo);
        List<Payment> payments = db.getPaymentsFor(Payment.TARGET_SESSION, sessionId);
        assertEquals(1, payments.size());
        Payment payment = payments.get(0);
        assertEquals(total, payment.amount);
        assertEquals(method, payment.method);
        assertEquals(transactionId, payment.transactionId);
        assertEquals(session.invoiceNo, payment.note);
    }
}
