package org.uic.barcode.test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.zip.Deflater;

import org.junit.Test;
import org.uic.barcode.Decoder;
import org.uic.barcode.staticFrame.DataRecord;
import org.uic.barcode.staticFrame.GENERICDataRecord;
import org.uic.barcode.ticket.EncodingFormatException;

/**
 * Malformed static frames must be rejected with an EncodingFormatException.
 */
public class StaticFrameMalformedDataTest {

	@Test public void decodesConsecutiveRecords() throws Exception {
		
		byte[] frame = frame(ascii("1080AA010015abc" + "1080BB010012" + "1080CC010016defg"));
		
		List<DataRecord> records = new Decoder(frame).getStaticFrame().getDataRecords();
		
		assertEquals(3, records.size());
		assertEquals("1080AA", records.get(0).getIdTag());
		assertArrayEquals(ascii("abc"), ((GENERICDataRecord) records.get(0)).getContent());
		assertEquals("1080BB", records.get(1).getIdTag());
		assertArrayEquals(new byte[0], ((GENERICDataRecord) records.get(1)).getContent());
		assertEquals("1080CC", records.get(2).getIdTag());
		assertArrayEquals(ascii("defg"), ((GENERICDataRecord) records.get(2)).getContent());
	}

	@Test public void rejectsOversizedDecompressedData() throws Exception {
		
		byte[] content = new byte[100 * 1024];
		Arrays.fill(content, (byte) ' ');
		byte[] record = ascii("1080AA019999");
		System.arraycopy(record, 0, content, 0, record.length);
		
		EncodingFormatException e = assertRejected(frame(content));
		
		assertEquals("Decompressed data exceed the maximum size", e.getMessage());
	}

	@Test public void rejectsRecordLengthSmallerThanItsHeader() throws Exception {
		assertRejected(frame(ascii("1080AA010011abc")));
	}

	@Test public void rejectsNonNumericRecordLength() throws Exception {
		assertRejected(frame(ascii("1080AA01xxxxabc")));
	}

	@Test public void rejectsInvalidCompressedDataLength() throws Exception {
		byte[] compressed = compress(ascii("1080AA010015abc"));
		assertRejected(frame("xxxx", compressed));
		assertRejected(frame("-001", compressed));
	}

	@Test public void rejectsTicketWithValueOutOfRange() throws Exception {
		ByteArrayOutputStream record = new ByteArrayOutputStream();
		record.write(ascii("U_FLEX130016"));
		//the issuing year is encoded as 2271, the allowed range is 2016..2269
		record.write(new byte[] {(byte) 0xD0, 0x33, 0x7F, (byte) 0xF1});
		assertRejected(frame(record.toByteArray()));
	}

	@Test public void rejectsTruncatedHeader() throws Exception {
		byte[] frame = frame(ascii("1080AA010015abc"));
		for (int length = 0; length < 82; length++) {
			assertRejected(Arrays.copyOf(frame, length));
		}
	}

	private static EncodingFormatException assertRejected(byte[] data) {
		return assertThrows(EncodingFormatException.class, () -> new Decoder(data));
	}

	private static byte[] frame(byte[] content) throws Exception {
		byte[] compressed = compress(content);
		return frame(String.format("%04d", compressed.length), compressed);
	}

	private static byte[] frame(String length, byte[] compressed) throws Exception {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		out.write(ascii("#UT02108000001"));
		out.write(new byte[64]);
		out.write(ascii(length));
		out.write(compressed);
		return out.toByteArray();
	}

	private static byte[] compress(byte[] content) {
		Deflater deflater = new Deflater();
		deflater.setInput(content);
		deflater.finish();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buffer = new byte[2048];
		while (!deflater.finished()) {
			out.write(buffer, 0, deflater.deflate(buffer));
		}
		deflater.end();
		return out.toByteArray();
	}

	private static byte[] ascii(String value) {
		return value.getBytes(StandardCharsets.US_ASCII);
	}

}
