
package com.paylink.paylink.Notifications.provider;

import com.paylink.paylink.Notifications.model.NotificationChannel;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ProviderSelector {

    private final List<NotificationProvider> providers;

    public ProviderSelector(List<NotificationProvider> providers) {
        this.providers = providers;
    }

    public NotificationProvider getProvider(NotificationChannel channel) {

        return providers.stream()
                .filter(provider -> provider.getChannel() == channel)
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No provider found for channel: " + channel));
    }
}
