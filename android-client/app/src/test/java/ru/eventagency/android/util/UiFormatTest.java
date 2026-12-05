package ru.eventagency.android.util;
import org.junit.Test;import static org.junit.Assert.*;
public class UiFormatTest {
 @Test public void passwordRules(){assertFalse(UiFormat.validPassword("short"));assertTrue(UiFormat.validPassword("long-enough-123"));}
 @Test public void eventTitleValidation(){assertFalse(UiFormat.validEventTitle("  "));assertTrue(UiFormat.validEventTitle("Свадьба"));}
 @Test public void statusTranslated(){assertEquals("Запланировано",UiFormat.status("PLANNED"));assertEquals("Ожидает",UiFormat.status("Ожидает"));}
}
