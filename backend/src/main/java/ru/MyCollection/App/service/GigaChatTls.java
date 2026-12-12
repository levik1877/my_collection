package ru.MyCollection.App.service;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;

public final class GigaChatTls {
    private GigaChatTls() {}

    public static SSLContext context() {
        try {
            var defaults = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            defaults.init((KeyStore) null);
            var store = KeyStore.getInstance(KeyStore.getDefaultType());
            store.load(null, null);
            int index = 0;
            for (var manager : defaults.getTrustManagers()) {
                if (manager instanceof X509TrustManager trustManager) {
                    for (var certificate : trustManager.getAcceptedIssuers())
                        store.setCertificateEntry("default-" + index++, certificate);
                }
            }
            // Official source: https://gu-st.ru/content/lending/russian_trusted_root_ca_pem.crt
            try (var stream = GigaChatTls.class.getResourceAsStream("/certs/russian_trusted_root_ca.pem")) {
                if (stream == null) throw new IllegalStateException("GigaChat CA certificate is missing");
                var certificate = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(stream);
                certificate.checkValidity();
                certificate.verify(certificate.getPublicKey());
                store.setCertificateEntry("russian-trusted-root", certificate);
            }
            var factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            factory.init(store);
            var context = SSLContext.getInstance("TLS");
            context.init(null, factory.getTrustManagers(), null);
            return context;
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot initialize GigaChat TLS trust", exception);
        }
    }
}
