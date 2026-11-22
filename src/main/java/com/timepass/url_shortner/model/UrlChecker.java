package com.timepass.url_shortner.model;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;

import org.springframework.stereotype.Component;

@Component
public class UrlChecker {

    private static final String MY_DOMAIN = "";

    public void validateUrl(String url){
        try {

            URI uri = new URI(url);
            String host = uri.getHost();

            if (host == null)
                throw new IllegalArgumentException("Host is null in Url");
            else if (host.equalsIgnoreCase(MY_DOMAIN) || host.endsWith("." + MY_DOMAIN))
                throw new IllegalArgumentException("Cannot Shorter Url From Our Domain");

            InetAddress address = InetAddress.getByName(host);
            if (address.isLoopbackAddress() || address.isAnyLocalAddress() || address.isSiteLocalAddress()) {
                throw new IllegalArgumentException("Refused to access private or our local ip's");
            }
        } catch (URISyntaxException | UnknownHostException e) {

        }
    }
}