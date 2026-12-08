package io.legado.app.data.repository.ai

import java.util.Random
import kotlin.math.pow

/**
 * Generator for Alibaba WAF ssxmod_itna and ssxmod_itna2 anti-bot tracking cookies.
 * Ports the algorithm from Rfym21/Qwen2API (LZW compression + custom Base64 alphabet).
 */
object QwenSsxmodGenerator {

    private const val CUSTOM_BASE64_CHARS =
        "DGi0YA7BemWnQjCl4_bR3f8SKIF9tUz/xhr2oEOgPpac=61ZqwTudLkM5vHyNXsVJ"

    private val random = Random()

    data class SsxmodCookies(
        val ssxmodItna: String,
        val ssxmodItna2: String,
        val timestamp: Long
    )

    private val DEFAULT_FIELDS = listOf(
        "84985177a19a010dea49", // 0: deviceId
        "websdk-2.3.15d",        // 1: sdkVersion
        "1765348410850",         // 2: initTimestamp
        "91",                    // 3
        "1|15",                  // 4
        "zh-CN",                 // 5: language
        "-480",                  // 6: timezoneOffset
        "16705151|12791",        // 7: colorDepth
        "1470|956|283|797|158|0|1470|956|1470|798|0|0", // 8: screenInfo
        "5",                     // 9
        "Win32",                 // 10: platform
        "10",                    // 11
        "ANGLE (NVIDIA, NVIDIA GeForce RTX 3080 Direct3D11 vs_5_0 ps_5_0, D3D11)|Google Inc. (NVIDIA)", // 12
        "30|30",                 // 13
        "0",                     // 14
        "28",                    // 15
        "5|3287780406",          // 16: pluginCount|hash
        "1223172867",            // 17: canvas hash
        "1337619337",            // 18: ua hash
        "1",                     // 19
        "0",                     // 20
        "1",                     // 21
        "0",                     // 22
        "P",                     // 23: mode
        "0",                     // 24
        "0",                     // 25
        "0",                     // 26
        "416",                   // 27
        "Google Inc.",           // 28: vendor
        "8",                     // 29
        "-1|0|0|0|0",            // 30: touchInfo
        "2560456511",            // 31: ua hash 2
        "11",                    // 32
        "",                      // 33: timestamp placeholder
        "3669834779",            // 34: doc url hash
        "0",                     // 35
        "38"                     // 36: doc prop hash
    )

    fun generate(): SsxmodCookies {
        val now = System.currentTimeMillis()
        val fields = DEFAULT_FIELDS.toMutableList()

        // 16: split "count|hash"
        fields[16] = "5|${randomHash()}"
        // 17, 18, 31, 34
        fields[17] = randomHash().toString()
        fields[18] = randomHash().toString()
        fields[31] = randomHash().toString()
        fields[34] = randomHash().toString()
        // 36: 10..100
        fields[36] = (random.nextInt(91) + 10).toString()
        // 33: current timestamp
        fields[33] = now.toString()

        val ssxmodItnaData = fields.joinToString("^")
        val ssxmodItna = "1-" + customEncode(ssxmodItnaData)

        val ssxmodItna2Data = listOf(
            fields[0],   // deviceId
            fields[1],   // sdkVersion
            fields[23],  // mode (P)
            "0", "", "0", "", "", "0",
            "0", "0",
            fields[32],  // 11
            fields[33],  // current timestamp
            "0", "0", "0", "0", "0"
        ).joinToString("^")
        val ssxmodItna2 = "1-" + customEncode(ssxmodItna2Data)

        return SsxmodCookies(
            ssxmodItna = ssxmodItna,
            ssxmodItna2 = ssxmodItna2,
            timestamp = now
        )
    }

    private fun randomHash(): Long {
        return (random.nextDouble() * 4294967296.0).toLong()
    }

    private fun customEncode(data: String): String {
        return lzwCompress(data, 6) { index ->
            CUSTOM_BASE64_CHARS[index]
        }
    }

    private fun lzwCompress(data: String?, bits: Int, charFunc: (Int) -> Char): String {
        if (data == null) return ""

        val dict = HashMap<String, Int>()
        val dictToCreate = HashMap<String, Boolean>()
        var w = ""
        var enlargeIn = 2
        var dictSize = 3
        var numBits = 2
        val result = StringBuilder()
        var value = 0
        var position = 0

        for (i in data.indices) {
            val c = data[i]
            val cStr = c.toString()

            if (!dict.containsKey(cStr)) {
                dict[cStr] = dictSize++
                dictToCreate[cStr] = true
            }

            val wc = w + c
            if (dict.containsKey(wc)) {
                w = wc
            } else {
                if (dictToCreate.containsKey(w)) {
                    val firstChar = w[0].code
                    if (firstChar < 256) {
                        for (j in 0 until numBits) {
                            value = value shl 1
                            if (position == bits - 1) {
                                position = 0
                                result.append(charFunc(value))
                                value = 0
                            } else {
                                position++
                            }
                        }
                        var charCode = firstChar
                        for (j in 0 until 8) {
                            value = (value shl 1) or (charCode and 1)
                            if (position == bits - 1) {
                                position = 0
                                result.append(charFunc(value))
                                value = 0
                            } else {
                                position++
                            }
                            charCode = charCode shr 1
                        }
                    } else {
                        var charCode = 1
                        for (j in 0 until numBits) {
                            value = (value shl 1) or charCode
                            if (position == bits - 1) {
                                position = 0
                                result.append(charFunc(value))
                                value = 0
                            } else {
                                position++
                            }
                            charCode = 0
                        }
                        charCode = firstChar
                        for (j in 0 until 16) {
                            value = (value shl 1) or (charCode and 1)
                            if (position == bits - 1) {
                                position = 0
                                result.append(charFunc(value))
                                value = 0
                            } else {
                                position++
                            }
                            charCode = charCode shr 1
                        }
                    }
                    enlargeIn--
                    if (enlargeIn == 0) {
                        enlargeIn = 2.0.pow(numBits.toDouble()).toInt()
                        numBits++
                    }
                    dictToCreate.remove(w)
                } else {
                    var charCode = dict[w] ?: 0
                    for (j in 0 until numBits) {
                        value = (value shl 1) or (charCode and 1)
                        if (position == bits - 1) {
                            position = 0
                            result.append(charFunc(value))
                            value = 0
                        } else {
                            position++
                        }
                        charCode = charCode shr 1
                    }
                }

                enlargeIn--
                if (enlargeIn == 0) {
                    enlargeIn = 2.0.pow(numBits.toDouble()).toInt()
                    numBits++
                }

                dict[wc] = dictSize++
                w = cStr
            }
        }

        if (w.isNotEmpty()) {
            if (dictToCreate.containsKey(w)) {
                val firstChar = w[0].code
                if (firstChar < 256) {
                    for (j in 0 until numBits) {
                        value = value shl 1
                        if (position == bits - 1) {
                            position = 0
                            result.append(charFunc(value))
                            value = 0
                        } else {
                            position++
                        }
                    }
                    var charCode = firstChar
                    for (j in 0 until 8) {
                        value = (value shl 1) or (charCode and 1)
                        if (position == bits - 1) {
                            position = 0
                            result.append(charFunc(value))
                            value = 0
                        } else {
                            position++
                        }
                        charCode = charCode shr 1
                    }
                } else {
                    var charCode = 1
                    for (j in 0 until numBits) {
                        value = (value shl 1) or charCode
                        if (position == bits - 1) {
                            position = 0
                            result.append(charFunc(value))
                            value = 0
                        } else {
                            position++
                        }
                        charCode = 0
                    }
                    charCode = firstChar
                    for (j in 0 until 16) {
                        value = (value shl 1) or (charCode and 1)
                        if (position == bits - 1) {
                            position = 0
                            result.append(charFunc(value))
                            value = 0
                        } else {
                            position++
                        }
                        charCode = charCode shr 1
                    }
                }
                enlargeIn--
                if (enlargeIn == 0) {
                    numBits++
                }
                dictToCreate.remove(w)
            } else {
                var charCode = dict[w] ?: 0
                for (j in 0 until numBits) {
                    value = (value shl 1) or (charCode and 1)
                    if (position == bits - 1) {
                        position = 0
                        result.append(charFunc(value))
                        value = 0
                    } else {
                        position++
                    }
                    charCode = charCode shr 1
                }
            }
            enlargeIn--
            if (enlargeIn == 0) {
                numBits++
            }
        }

        var charCode = 2
        for (j in 0 until numBits) {
            value = (value shl 1) or (charCode and 1)
            if (position == bits - 1) {
                position = 0
                result.append(charFunc(value))
                value = 0
            } else {
                position++
            }
            charCode = charCode shr 1
        }

        while (true) {
            value = value shl 1
            if (position == bits - 1) {
                result.append(charFunc(value))
                break
            }
            position++
        }

        return result.toString()
    }
}
