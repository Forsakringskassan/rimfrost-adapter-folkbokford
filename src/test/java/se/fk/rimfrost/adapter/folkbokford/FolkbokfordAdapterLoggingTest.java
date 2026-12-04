package se.fk.rimfrost.adapter.folkbokford;

import com.github.tomakehurst.wiremock.WireMockServer;
import io.quarkus.test.component.QuarkusComponentTest;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import se.fk.rimfrost.adapter.folkbokford.dto.ImmutableFolkbokfordRequest;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * DBG-FR-11: personnummer får inte förekomma i loggrader eller undantagsmeddelanden.
 */
@QuarkusComponentTest(useSystemConfigSources = true, value =
{
      FolkbokfordMapper.class
})
public class FolkbokfordAdapterLoggingTest
{
   private static WireMockServer server;

   // Rotloggern, så att även loggrader från Jersey/Apache-klienten kontrolleras
   private final org.jboss.logmanager.Logger rootLogger = org.jboss.logmanager.Logger.getLogger("");

   private final List<LogRecord> records = new ArrayList<>();

   private final Handler captureHandler = new Handler()
   {
      @Override
      public void publish(LogRecord record)
      {
         // INFO och uppåt motsvarar produktionsnivån. Apache HttpClient loggar request-raden
         // (med personnumret i URL:en) på DEBUG, se krav.md.
         if (record.getLevel().intValue() >= Level.INFO.intValue())
         {
            records.add(record);
         }
      }

      @Override
      public void flush()
      {
      }

      @Override
      public void close()
      {
      }
   };

   @BeforeAll
   public static void setup()
   {
      server = new WireMockServer(
            options()
                  .dynamicPort()
                  .usingFilesUnderDirectory("src/test/resources"));
      server.start();

      System.setProperty("folkbokford.api.base-url", server.baseUrl());
   }

   @AfterAll
   public static void teardown()
   {
      if (server != null)
      {
         server.stop();
      }
   }

   @BeforeEach
   void addHandler()
   {
      records.clear();
      rootLogger.addHandler(captureHandler);
   }

   @AfterEach
   void removeHandler()
   {
      rootLogger.removeHandler(captureHandler);
   }

   @Test
   void notFoundLoggarIntePersonnummer(FolkbokfordAdapter adapter)
   {
      assertNoPersonnummer(adapter, "19990103-9999", FolkbokfordException.ErrorType.NOT_FOUND);
   }

   @Test
   void badRequestLoggarIntePersonnummer(FolkbokfordAdapter adapter)
   {
      assertNoPersonnummer(adapter, "19990102-9999", FolkbokfordException.ErrorType.BAD_REQUEST);
   }

   @Test
   void serverfelLoggarIntePersonnummer(FolkbokfordAdapter adapter)
   {
      assertNoPersonnummer(adapter, "19990104-9999", FolkbokfordException.ErrorType.UNEXPECTED_ERROR);
   }

   @Test
   void serviceUnavailableLoggarIntePersonnummer(FolkbokfordAdapter adapter)
   {
      assertNoPersonnummer(adapter, "19990101-1234", FolkbokfordException.ErrorType.SERVICE_UNAVAILABLE);
   }

   @Test
   void deserialiseringsfelLoggarIntePersonnummer(FolkbokfordAdapter adapter)
   {
      assertNoPersonnummer(adapter, "19990101-2222", FolkbokfordException.ErrorType.UNEXPECTED_ERROR);
   }

   @Test
   void mappningsfelLoggarIntePersonnummer(FolkbokfordAdapter adapter)
   {
      assertNoPersonnummer(adapter, "19990101-4444", FolkbokfordException.ErrorType.UNEXPECTED_ERROR);
   }

   @Test
   void anslutningsfelLoggarIntePersonnummer(FolkbokfordAdapter adapter)
   {
      assertNoPersonnummer(adapter, "19990101-3333", FolkbokfordException.ErrorType.UNEXPECTED_ERROR);
   }

   private void assertNoPersonnummer(FolkbokfordAdapter adapter, String personnummer,
         FolkbokfordException.ErrorType expectedType)
   {
      var request = ImmutableFolkbokfordRequest.builder().personnummer(personnummer).build();

      var exception = assertThrows(FolkbokfordException.class, () -> adapter.getFolkbokfordInfo(request));

      assertEquals(expectedType, exception.getErrorType());
      assertNotContains(personnummer, exception, "undantaget");

      // Alla felvägar loggar; utan loggrader skulle testet inte bevisa något
      assertFalse(records.isEmpty(), "Förväntade minst en loggrad");
      for (var record : records)
      {
         assertNotNull(record.getMessage());
         assertFalse(record.getMessage().contains(personnummer),
               "Loggraden innehåller personnummer: " + record.getMessage());
         assertNotContains(personnummer, record.getThrown(), "loggradens undantag");
      }
   }

   private static void assertNotContains(String personnummer, Throwable throwable, String what)
   {
      if (throwable == null)
      {
         return;
      }
      // Hela stacktracen, så att både cause-kedjan och suppressed exceptions kontrolleras
      var stackTrace = new StringWriter();
      throwable.printStackTrace(new PrintWriter(stackTrace));
      assertFalse(stackTrace.toString().contains(personnummer),
            "Stacktracen för " + what + " innehåller personnummer:\n" + stackTrace);
   }
}
