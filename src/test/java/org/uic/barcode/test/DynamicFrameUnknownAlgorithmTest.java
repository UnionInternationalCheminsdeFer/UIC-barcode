package org.uic.barcode.test;

import static org.junit.Assert.assertEquals;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Provider;
import java.security.Security;
import java.security.spec.ECGenParameterSpec;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.Before;
import org.junit.Test;
import org.uic.barcode.Decoder;
import org.uic.barcode.Encoder;
import org.uic.barcode.dynamicFrame.Constants;
import org.uic.barcode.dynamicFrame.api.IDynamicFrame;
import org.uic.barcode.test.utils.SimpleUICTestTicket;

/**
 * An algorithm not supported by any provider must be reported by the return code.
 */
public class DynamicFrameUnknownAlgorithmTest {

	private KeyPair keyPair;

	private IDynamicFrame frame;

	@Before public void initialize() throws Exception {
		Provider provider = new BouncyCastleProvider();
		Security.addProvider(provider);
		KeyPairGenerator generator = KeyPairGenerator.getInstance("EC", provider);
		generator.initialize(new ECGenParameterSpec("secp256r1"));
		keyPair = generator.generateKeyPair();

		Encoder encoder = new Encoder(SimpleUICTestTicket.getUicTestTicket(), null, Encoder.UIC_BARCODE_TYPE_DOSIPAS, 1, 13);
		encoder.setLevel1Algs("SHA256withECDSA", Constants.KG_EC_256);
		encoder.signLevel1("1080", keyPair.getPrivate(), "SHA256withECDSA", "1", provider);
		frame = new Decoder(encoder.encode()).getDynamicFrame();
	}

	@Test public void validatesKnownAlgorithmWithoutProvider() throws Exception {
		assertEquals(Constants.LEVEL1_VALIDATION_OK, frame.validateLevel1(keyPair.getPublic()));
	}

	@Test public void reportsUnknownAlgorithmWithoutProvider() throws Exception {
		//unassigned OID below the ECDSA signature algorithms
		frame.getLevel2Data().getLevel1Data().setLevel1SigningAlg("1.2.840.10045.4.9");
		assertEquals(Constants.LEVEL1_VALIDATION_SIG_ALG_NOT_IMPLEMENTED, frame.validateLevel1(keyPair.getPublic()));
	}

}
