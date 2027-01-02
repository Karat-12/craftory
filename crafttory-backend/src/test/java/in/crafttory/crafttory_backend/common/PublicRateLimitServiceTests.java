package in.crafttory.crafttory_backend.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import in.crafttory.crafttory_backend.common.service.PublicRateLimitService;
import java.sql.Timestamp;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

class PublicRateLimitServiceTests {
    @Test
    void bindsPostgresTimestampsForRateLimitQueries() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(anyString(), org.mockito.ArgumentMatchers.eq(Integer.class),
                org.mockito.ArgumentMatchers.anyString())).thenReturn(1);
        PublicRateLimitService limits = new PublicRateLimitService(jdbc);

        limits.check("orders", "127.0.0.1", 5, java.time.Duration.ofMinutes(1));
        limits.cleanupExpiredKeys();

        ArgumentCaptor<Object[]> queryArguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).update(contains("INSERT INTO public.enquiry_request_limits AS limits"),
                queryArguments.capture());
        Object[] boundValues = queryArguments.getValue();
        assertThat(boundValues).hasSize(5);
        for (int i = 1; i < boundValues.length; i++)
            assertThat(boundValues[i]).isInstanceOf(Timestamp.class);

        ArgumentCaptor<Object> cleanupArgument = ArgumentCaptor.forClass(Object.class);
        verify(jdbc).update(contains("DELETE FROM public.enquiry_request_limits"),
                cleanupArgument.capture());
        assertThat(cleanupArgument.getValue()).isInstanceOf(Timestamp.class);
    }
}
