package com.example.apnselector
import com.example.apnselector.data.WidgetState
import org.junit.Assert.*
import org.junit.Test
class WidgetStateTest {
 @Test fun securityClassification() {
  assertEquals(1,WidgetState.security(0))
  assertEquals(2,WidgetState.security(1))
  assertEquals(3,WidgetState.security(4))
  assertEquals(0,WidgetState.security(-1))
 }
 @Test fun reservedColors() {
  assertFalse(WidgetState.palette.contains(WidgetState.OPEN))
  assertFalse(WidgetState.palette.contains(WidgetState.WEAK))
 }
}
