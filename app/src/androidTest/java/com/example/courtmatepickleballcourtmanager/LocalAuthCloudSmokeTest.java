package com.example.courtmatepickleballcourtmanager;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertTrue;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.courtmatepickleballcourtmanager.security.AuthSession;
import java.util.UUID;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class LocalAuthCloudSmokeTest {
    @Test
    public void newAdminCanOpenCloudScreenWithoutAccidentallyEnablingRemoteActions() {
        // CI runs this on a new disposable emulator; the checkout tests use an in-memory DB.
        AuthSession.logout();
        String username = "qa_" + UUID.randomUUID().toString().substring(0, 8);
        String password = UUID.randomUUID().toString();
        try (ActivityScenario<LoginActivity> login = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.authTitle)).check(matches(withText("Thiết lập chủ sân")));
            onView(withId(R.id.authUsername)).perform(scrollTo(), replaceText(username), closeSoftKeyboard());
            onView(withId(R.id.authPassword)).perform(scrollTo(), replaceText(password), closeSoftKeyboard());
            onView(withId(R.id.authSubmit)).perform(scrollTo(), click());
            onView(withId(R.id.tvLoggedInRole)).check(matches(isDisplayed()));
            assertTrue(AuthSession.isAdmin());
            try (ActivityScenario<CloudBookingsActivity> cloud = ActivityScenario.launch(CloudBookingsActivity.class)) {
                onView(withId(R.id.cloudUsername)).check(matches(isEnabled()));
                onView(withId(R.id.cloudAddBooking)).check(matches(not(isEnabled())));
                onView(withId(R.id.cloudAddCourt)).check(matches(not(isEnabled())));
                onView(withId(R.id.cloudPreviousPage)).check(matches(not(isEnabled())));
                onView(withId(R.id.cloudNextPage)).check(matches(not(isEnabled())));
            }
        } finally {
            AuthSession.logout();
        }
    }
}
