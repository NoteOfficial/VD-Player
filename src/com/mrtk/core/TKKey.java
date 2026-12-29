package com.mrtk.core;

import android.util.Base64;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import org.json.JSONObject;

final class TKKey {
    private static final String PUB = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEArH9r9xkwfTbda+dkxjf5xadVpoEV31elP11RkPAF+Q3P7PK0fMTkjGDURope8tXVPfNhsRpu4mbpAT39P4QoHZpYdnt0ya+8IydYkRgauQ3ie5Et6iMksHRaAPvvq5dP8SkzZdseeGHzl4y3oyT4G084MiyAf7SNaL8s4I07m12ggAx6MCAPrSseNKBIc36KgEHF/kLh7hAr+BIM6fCvxJBd3jo8s5lMnRAaZR3cOSbgJGKLjWAh/cO0cKTwoTGlVrZhd646ICBX8JjLi8X+/nz8LQDW+ve31KZ4QomlaOSWtAt96Uxk1Q0OaBUXu26j1eeWgQqIH+5Ga8+/F6fgcQIDAQAB";

    static JSONObject open(String raw) {
        try {
            JSONObject box = new JSONObject(raw);
            byte[] data = Base64.decode(box.getString("data"), Base64.DEFAULT);
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initVerify(KeyFactory.getInstance("RSA").generatePublic(
                    new X509EncodedKeySpec(Base64.decode(PUB, Base64.DEFAULT))));
            s.update(data);
            if (!s.verify(Base64.decode(box.getString("sig"), Base64.DEFAULT))) return null;
            return new JSONObject(new String(data, "UTF-8"));
        } catch (Exception e) {
            return null;
        }
    }
}
