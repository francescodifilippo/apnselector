package com.example.apnselector
import com.example.apnselector.data.ColorContrast
import org.junit.Assert.*
import org.junit.Test
class ColorContrastTest {
 @Test fun contrast() {
  assertEquals(0xff000000.toInt(),ColorContrast.foreground(0xffffff00.toInt()))
  assertEquals(0xffffffff.toInt(),ColorContrast.foreground(0xff000000.toInt()))
 }
 @Test fun hex() {
  assertEquals(0xff123456.toInt(),ColorContrast.parse("#123456"))
  assertNull(ColorContrast.parse("123"))
 }
}
