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

@file:OptIn(OnlyForUseByGeneratedProtoCode::class)

package protokt.v1.testing

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import protokt.v1.Collections
import protokt.v1.DurationConverter
import protokt.v1.OnlyForUseByGeneratedProtoCode
import protokt.v1.UnknownField
import protokt.v1.UnknownFieldSet
import protokt.v1.google.protobuf.Struct
import protokt.v1.google.protobuf.Value
import java.time.Duration
import protokt.v1.google.protobuf.Duration as ProtobufDuration

class ReviewFindingsTest {
    @Test
    fun `a list built from a builder does not change when the builder is used again`() {
        val builder = Collections.listBuilder<Int>()
        builder.add(1)
        val first = builder.build()

        builder.add(2)

        assertThat(first).containsExactly(1)
    }

    @Test
    fun `deserializing a wrapped oneof value does not convert it`() {
        val oneByteUuid = byteArrayOf(0x12, 0x01, 0x00)

        assertDoesNotThrow { OneofWrappers.deserialize(oneByteUuid) }
    }

    @Test
    fun `a negative fractional java duration converts to same-signed seconds and nanos`() {
        val halfSecondAgo =
            ProtobufDuration {
                seconds = 0
                nanos = -500_000_000
            }

        val roundTripped = DurationConverter.unwrap(DurationConverter.wrap(halfSecondAgo))

        assertThat(DurationConverter.wrap(halfSecondAgo)).isEqualTo(Duration.ofMillis(-500))
        assertThat(roundTripped.seconds <= 0 && roundTripped.nanos <= 0).isTrue()
    }

    @Test
    fun `an unknown field cannot be created with field number zero`() {
        val result = runCatching { UnknownField.varint(0u, 1) }

        assertThat(result.isFailure).isTrue()
    }

    @Test
    fun `an unknown field number above the protobuf limit does not alias a smaller one`() {
        val aliasing = 536870913u
        val fields = UnknownFieldSet.Builder().apply { runCatching { add(UnknownField.varint(aliasing, 7)) } }.build()
        val message = Wrappers { unknownFields = fields }

        val reread = Wrappers.deserialize(message.serialize())

        assertThat(reread.unknownFields.contains(1u)).isFalse()
    }

    @Test
    fun `looking up a key of the wrong type in a string-keyed map returns null`() {
        val struct = Struct { fields = mapOf("a" to Value { kind = Value.Kind.BoolValue(true) }) }

        @Suppress("UNCHECKED_CAST")
        val untyped = struct.fields as Map<Any, Any>

        assertDoesNotThrow { untyped[1] }
        assertThat(untyped[1]).isNull()
    }

    @Test
    fun `a bytes slice field does not change when the input array is reused`() {
        val input = SliceModel { slice = protokt.v1.BytesSlice.from("asdf".toByteArray()) }.serialize()
        val message = SliceModel.deserialize(input)
        val before = message.slice.toBytes()

        input.fill(0)

        assertThat(message.slice.toBytes()).isEqualTo(before)
    }
}
