package com.despensaisabel.pos.service.arca;

import com.despensaisabel.pos.model.ArcaConfig;
import com.despensaisabel.pos.model.ArcaCsrBundle;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x500.X500NameBuilder;
import org.bouncycastle.asn1.x500.style.BCStyle;
import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.CMSSignedDataGenerator;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.openssl.PEMDecryptorProvider;
import org.bouncycastle.openssl.PEMEncryptedKeyPair;
import org.bouncycastle.openssl.PEMKeyPair;
import org.bouncycastle.openssl.PEMParser;
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter;
import org.bouncycastle.openssl.jcajce.JcaPEMWriter;
import org.bouncycastle.openssl.jcajce.JceOpenSSLPKCS8DecryptorProviderBuilder;
import org.bouncycastle.openssl.jcajce.JcePEMDecryptorProviderBuilder;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.InputDecryptorProvider;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder;
import org.bouncycastle.pkcs.PKCS10CertificationRequest;
import org.bouncycastle.pkcs.PKCS8EncryptedPrivateKeyInfo;
import org.bouncycastle.pkcs.jcajce.JcaPKCS10CertificationRequestBuilder;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.Security;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Base64;
import java.util.Enumeration;
import java.util.List;

public class ArcaCryptoService {

    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    public ArcaCsrBundle generateKeyAndCsr(String cuitRaw, String razonSocial, String aliasNombre, Path outputDir) {
        String cuit = CuitValidator.cleanDigits(cuitRaw);
        if (!CuitValidator.isValid(cuit)) {
            throw new ArcaException("Ingresá un CUIT válido de 11 dígitos antes de generar el pedido (.csr).", false);
        }
        String org = (razonSocial == null || razonSocial.isBlank()) ? "GorillaCMF" : razonSocial.trim();
        String cn = (aliasNombre == null || aliasNombre.isBlank()) ? "gorillacmf" : aliasNombre.trim().replaceAll("[^a-zA-Z0-9_-]", "");
        if (cn.isBlank()) {
            cn = "gorillacmf";
        }

        try {
            Files.createDirectories(outputDir);
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA", BouncyCastleProvider.PROVIDER_NAME);
            kpg.initialize(2048);
            KeyPair keyPair = kpg.generateKeyPair();

            X500NameBuilder nameBuilder = new X500NameBuilder(BCStyle.INSTANCE);
            nameBuilder.addRDN(BCStyle.C, "AR");
            nameBuilder.addRDN(BCStyle.O, org);
            nameBuilder.addRDN(BCStyle.CN, cn);
            nameBuilder.addRDN(BCStyle.SERIALNUMBER, "CUIT " + cuit);
            X500Name subject = nameBuilder.build();

            ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA")
                    .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                    .build(keyPair.getPrivate());
            PKCS10CertificationRequest csr = new JcaPKCS10CertificationRequestBuilder(subject, keyPair.getPublic())
                    .build(signer);

            Path keyPath = outputDir.resolve("arca_" + cuit + ".key");
            Path csrPath = outputDir.resolve("arca_" + cuit + ".csr");

            try (Writer keyWriter = Files.newBufferedWriter(keyPath, StandardCharsets.UTF_8);
                 JcaPEMWriter pemWriter = new JcaPEMWriter(keyWriter)) {
                pemWriter.writeObject(keyPair.getPrivate());
            }

            try (Writer csrWriter = Files.newBufferedWriter(csrPath, StandardCharsets.UTF_8);
                 JcaPEMWriter pemWriter = new JcaPEMWriter(csrWriter)) {
                pemWriter.writeObject(csr);
            }

            return new ArcaCsrBundle(keyPath, csrPath);
        } catch (ArcaException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ArcaException("No se pudo generar la clave privada y el pedido CSR: " + ex.getMessage(), ex, false);
        }
    }

    public String signTraCmsBase64(byte[] traXmlBytes, ArcaConfig config) {
        if (config == null || config.getCertificadoPath().isBlank()) {
            throw new ArcaException("Falta configurar el certificado digital de ARCA (.crt o .p12) en Ajustes.", false);
        }
        Path certPath = Path.of(config.getCertificadoPath());
        if (!Files.exists(certPath)) {
            throw new ArcaException("No se encontró el archivo de certificado: " + certPath, false);
        }

        try {
            X509Certificate cert;
            PrivateKey privateKey;
            String lowerName = certPath.getFileName().toString().toLowerCase();

            if (lowerName.endsWith(".p12") || lowerName.endsWith(".pfx")) {
                char[] pwd = config.getCertificadoPassword().toCharArray();
                KeyStore ks = KeyStore.getInstance("PKCS12");
                try (InputStream in = Files.newInputStream(certPath)) {
                    ks.load(in, pwd);
                }
                String alias = findFirstKeyAlias(ks);
                if (alias == null) {
                    throw new ArcaException("El archivo .p12 no contiene una clave privada válida.", false);
                }
                privateKey = (PrivateKey) ks.getKey(alias, pwd);
                cert = (X509Certificate) ks.getCertificate(alias);
            } else {
                if (config.getClavePrivadaPath().isBlank()) {
                    throw new ArcaException("Cuando usás un certificado .crt también tenés que indicar el archivo de clave privada (.key).", false);
                }
                Path keyPath = Path.of(config.getClavePrivadaPath());
                if (!Files.exists(keyPath)) {
                    throw new ArcaException("No se encontró el archivo de clave privada: " + keyPath, false);
                }
                cert = loadX509Certificate(certPath);
                privateKey = loadPemPrivateKey(keyPath, config.getCertificadoPassword());
            }

            CMSSignedDataGenerator generator = new CMSSignedDataGenerator();
            ContentSigner sha256Signer = new JcaContentSignerBuilder("SHA256withRSA")
                    .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                    .build(privateKey);
            generator.addSignerInfoGenerator(
                    new JcaSignerInfoGeneratorBuilder(
                            new JcaDigestCalculatorProviderBuilder()
                                    .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                                    .build())
                            .build(sha256Signer, cert));
            generator.addCertificates(new JcaCertStore(List.of(cert)));

            CMSSignedData signedData = generator.generate(new CMSProcessableByteArray(traXmlBytes), true);
            return Base64.getEncoder().encodeToString(signedData.getEncoded());
        } catch (ArcaException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ArcaException("Error al firmar credenciales con tu certificado digital: " + ex.getMessage(), ex, false);
        }
    }

    private String findFirstKeyAlias(KeyStore ks) throws Exception {
        Enumeration<String> aliases = ks.aliases();
        while (aliases.hasMoreElements()) {
            String alias = aliases.nextElement();
            if (ks.isKeyEntry(alias)) {
                return alias;
            }
        }
        return null;
    }

    private X509Certificate loadX509Certificate(Path certPath) throws Exception {
        byte[] bytes = Files.readAllBytes(certPath);
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        try (InputStream in = new ByteArrayInputStream(bytes)) {
            return (X509Certificate) cf.generateCertificate(in);
        }
    }

    private PrivateKey loadPemPrivateKey(Path keyPath, String password) throws Exception {
        JcaPEMKeyConverter converter = new JcaPEMKeyConverter().setProvider(BouncyCastleProvider.PROVIDER_NAME);
        try (Reader reader = Files.newBufferedReader(keyPath, StandardCharsets.UTF_8);
             PEMParser pemParser = new PEMParser(reader)) {
            Object obj = pemParser.readObject();
            if (obj == null) {
                throw new IOException("El archivo de clave privada está vacío o no tiene formato PEM.");
            }
            char[] pwd = password != null ? password.toCharArray() : new char[0];
            if (obj instanceof PEMKeyPair pair) {
                return converter.getKeyPair(pair).getPrivate();
            }
            if (obj instanceof PEMEncryptedKeyPair encrypted) {
                PEMDecryptorProvider decProv = new JcePEMDecryptorProviderBuilder()
                        .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                        .build(pwd);
                return converter.getKeyPair(encrypted.decryptKeyPair(decProv)).getPrivate();
            }
            if (obj instanceof org.bouncycastle.asn1.pkcs.PrivateKeyInfo pkInfo) {
                return converter.getPrivateKey(pkInfo);
            }
            if (obj instanceof PKCS8EncryptedPrivateKeyInfo encPkcs8) {
                InputDecryptorProvider decProv = new JceOpenSSLPKCS8DecryptorProviderBuilder()
                        .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                        .build(pwd);
                return converter.getPrivateKey(encPkcs8.decryptPrivateKeyInfo(decProv));
            }
            throw new IOException("Formato de clave privada no soportado: " + obj.getClass().getSimpleName());
        }
    }
}
