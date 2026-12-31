package jenkins.plugins.slack.user;

import hudson.model.User;
import hudson.tasks.Mailer;
import java.nio.charset.StandardCharsets;
import jenkins.plugins.slack.SlackNotifier;
import org.apache.commons.io.IOUtils;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClientStub;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponseStub;
import org.apache.hc.core5.http.HttpStatus;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.JenkinsSessionExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EmailSlackUserIdResolverRestartTest {

    @RegisterExtension
    private final JenkinsSessionExtension sessions = new JenkinsSessionExtension();

    @Test
    void resolvesUserIdAfterRestart() throws Throwable {
        sessions.then(j -> {
            Mailer.descriptor().setDefaultSuffix("@example.com");
            Mailer.descriptor().save();
            SlackNotifier.DescriptorImpl slack = j.jenkins.getDescriptorByType(SlackNotifier.DescriptorImpl.class);
            slack.setSlackUserIdResolver(new EmailSlackUserIdResolver());
            slack.save();

            assertEquals("W012A3CDE", resolveUserId(j, "alice"));
        });
        sessions.then(j -> assertEquals("W012A3CDE", resolveUserId(j, "bob")));
    }

    private static String resolveUserId(JenkinsRule j, String user) throws Exception {
        CloseableHttpResponseStub response = new CloseableHttpResponseStub(HttpStatus.SC_OK);
        response.setEntity(new StringEntity(IOUtils.toString(
                EmailSlackUserIdResolverTest.class.getResourceAsStream("lookUpByEmailResponseOK.json"), StandardCharsets.UTF_8)));
        CloseableHttpClientStub client = new CloseableHttpClientStub();
        client.setHttpResponse(response.toCloseableHttpResponse());

        SlackUserIdResolver resolver = j.jenkins.getDescriptorByType(SlackNotifier.DescriptorImpl.class).getSlackUserIdResolver();
        resolver.setAuthToken("token");
        resolver.setHttpClient(client);
        return resolver.findOrResolveUserId(User.getOrCreateByIdOrFullName(user));
    }
}
