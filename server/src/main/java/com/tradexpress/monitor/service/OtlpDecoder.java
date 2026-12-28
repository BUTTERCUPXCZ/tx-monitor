package com.tradexpress.monitor.service;

import com.google.protobuf.ByteString;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.util.JsonFormat;
import com.tradexpress.monitor.config.MonitorProperties;
import com.tradexpress.monitor.exception.IngestException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Reads OTLP request bodies: protobuf or JSON, plain or gzip, up to the size limit. */
@Component
@Profile("api")
public class OtlpDecoder {
  private static final Pattern HEX_ID = Pattern.compile("[0-9a-f]{16}|[0-9a-f]{32}");
  private static final Pattern ZEROS = Pattern.compile("0+");

  private final int maxBytes;

  public OtlpDecoder(MonitorProperties properties) {
    this.maxBytes = properties.ingest().maxBodyBytes();
  }

  /** Fills the builder. The limit applies after decompression, which stops compression bombs. */
  public void decode(InputStream body, String encoding, boolean json, Message.Builder builder) {
    byte[] bytes = read(body, encoding);
    try {
      if (json) {
        String text = new String(bytes, StandardCharsets.UTF_8);
        JsonFormat.parser().ignoringUnknownFields().merge(text, builder);
      } else {
        builder.mergeFrom(bytes);
      }
    } catch (InvalidProtocolBufferException e) {
      throw IngestException.invalid("The body is not valid OTLP data");
    }
  }

  private byte[] read(InputStream body, String encoding) {
    boolean gzip = "gzip".equalsIgnoreCase(encoding);
    if (!gzip && encoding != null && !"identity".equalsIgnoreCase(encoding)) {
      throw IngestException.unsupportedType();
    }
    try (InputStream in = gzip ? new GZIPInputStream(body) : body) {
      byte[] bytes = in.readNBytes(maxBytes + 1);
      if (bytes.length > maxBytes) {
        throw IngestException.tooLarge();
      }
      return bytes;
    } catch (IOException e) {
      throw IngestException.invalid("The body could not be read");
    }
  }

  /**
   * Returns a lower-case hex ID, or null when there is none. OTLP JSON writes IDs as hex, but the
   * protobuf JSON parser reads them as base64, so encoding them again gives back the original text.
   */
  static String hexId(ByteString id, boolean json) {
    String hex =
        json
            ? Base64.getEncoder().encodeToString(id.toByteArray()).toLowerCase(Locale.ROOT)
            : HexFormat.of().formatHex(id.toByteArray());
    return HEX_ID.matcher(hex).matches() && !ZEROS.matcher(hex).matches() ? hex : null;
  }
}
