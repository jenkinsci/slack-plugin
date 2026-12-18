package jenkins.plugins.slack.cache;

import org.apache.hc.core5.http.HttpStatus;
import org.apache.hc.core5.http.message.BasicHttpResponse;
import org.apache.hc.core5.util.TimeValue;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlackChannelIdCacheTest {

    @Test
    void waitsAsLongAsSlackAsksWhenRateLimited() {
        SlackChannelIdCache.RateLimitRetryStrategy strategy = new SlackChannelIdCache.RateLimitRetryStrategy();
        BasicHttpResponse response = new BasicHttpResponse(HttpStatus.SC_TOO_MANY_REQUESTS);
        response.setHeader("Retry-After", "30");

        assertTrue(strategy.retryRequest(response, 1, null));

        TimeValue interval = strategy.getRetryInterval(response, 1, null);
        assertEquals(30, interval.toSeconds());
    }
}
