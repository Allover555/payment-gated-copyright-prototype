package com.copyright.util;

import java.io.FileWriter;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;

public class KeyToFile {
    public static void main(String[] args) throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        KeyPair kp = gen.generateKeyPair();

        String priv = Base64.getEncoder().encodeToString(kp.getPrivate().getEncoded());
        String pub = Base64.getEncoder().encodeToString(kp.getPublic().getEncoded());

        // Write to files
        try (FileWriter fw = new FileWriter("generated_private_key.txt")) {
            fw.write(priv);
        }
        try (FileWriter fw = new FileWriter("generated_public_key.txt")) {
            fw.write(pub);
        }

        System.out.println("PRIV_LEN=" + priv.length());
        System.out.println("PUB_LEN=" + pub.length());
        System.out.println("PRIV_MOD4=" + (priv.length() % 4));
        System.out.println("Done. Keys written to generated_private_key.txt and generated_public_key.txt");
    }
}
