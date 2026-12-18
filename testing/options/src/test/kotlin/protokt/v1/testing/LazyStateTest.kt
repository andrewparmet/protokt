/*
 * Copyright (c) 2026 Toast, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package protokt.v1.testing

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import protokt.v1.google.protobuf.ListValue
import protokt.v1.google.protobuf.StringValue
import protokt.v1.google.protobuf.Value

class LazyStateTest {
    @Test
    fun `reading a wrapped field after sizing does not change what is serialized`() {
        val message = Wrappers.deserialize(timestampWithNegativeNanos)
        val sizeBeforeRead = message.serializedSize()

        message.instant
        val reserialized = assertDoesNotThrow<ByteArray> { message.serialize() }

        assertThat(reserialized).hasLength(sizeBeforeRead)
        assertThat(reserialized).isEqualTo(timestampWithNegativeNanos)
    }

    @Test
    fun `reading a wrapped field on a copy does not change the original`() {
        val original = Wrappers.deserialize(timestampWithNegativeNanos)
        original.serializedSize()

        original.copy { }.instant

        assertThat(assertDoesNotThrow<ByteArray> { original.serialize() }).isEqualTo(timestampWithNegativeNanos)
    }

    @Test
    fun `a string keeps its value after serialization`() {
        val message = StringValue { value = "\uD800" }
        val before = message.value
        val hashBefore = message.hashCode()

        message.serialize()

        assertThat(message.value).isEqualTo(before)
        assertThat(message.hashCode()).isEqualTo(hashBefore)
    }

    @Test
    fun `object methods do not throw on a default message with wrapped fields`() {
        val message = Wrappers.deserialize(byteArrayOf())

        assertDoesNotThrow { message.toString() }
        assertDoesNotThrow { message.hashCode() }
        assertDoesNotThrow { message == Wrappers.deserialize(byteArrayOf()) }
    }

    @Test
    fun `comparing a repeated field does not expose its backing list`() {
        val message = ListValue { values = listOf(Value { kind = Value.Kind.BoolValue(true) }) }
        var captured: Any? = null
        val capturing =
            object {
                override fun equals(other: Any?): Boolean {
                    captured = other
                    return false
                }

                override fun hashCode() =
                    0
            }

        message.values.equals(capturing)
        runCatching { (captured as MutableList<*>).clear() }

        assertThat(message.values).hasSize(1)
    }
}

private val timestampWithNegativeNanos =
    byteArrayOf(0x32, 0x0b, 0x10) + ByteArray(9) { 0xff.toByte() } + byteArrayOf(0x01)
