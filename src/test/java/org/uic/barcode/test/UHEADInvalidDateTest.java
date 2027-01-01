package org.uic.barcode.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.Test;
import org.uic.barcode.staticFrame.UHEADDataRecord;

/**
 * An invalid issuing date must not write to the error output.
 */
public class UHEADInvalidDateTest {

	@Test public void ignoresInvalidIssuingDateSilently() throws Exception {
		
		byte[] data = "U_HEAD0100531080123456789012        xxxxxxxxxxxx0DEEN".getBytes(StandardCharsets.US_ASCII);
		UHEADDataRecord record = new UHEADDataRecord();
		ByteArrayOutputStream errors = new ByteArrayOutputStream();
		PrintStream original = System.err;
		
		System.setErr(new PrintStream(errors, true));
		try {
			record.decode(data);
		} finally {
			System.setErr(original);
		}
		
		assertEquals("", errors.toString());
		assertNull(record.getIssuingDate());
		assertEquals("1080", record.getIssuer());
		assertEquals("DE", record.getLanguage());
	}

}
