package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import java.text.Normalizer

/**
 * A speech sound, such as `t͡ʃ`: one to eight symbols of the International Phonetic Alphabet.
 *
 * @property text The symbols of the sound. Two sounds are equal if they have the same symbols in the same order.
 */
@Serializable(with = SpeechSoundSerializer::class)
@JvmInline
public value class SpeechSound private constructor(
    public val text: String,
) : ObservationParameter {
    /** The symbols of the sound. */
    override fun toString(): String = text

    public companion object {
        private const val MAX_SYMBOLS = 8

        /**
         * Reads a sound from its text, or returns `null` if the text is not one to eight symbols.
         *
         * Many symbols look like another character. For example, U+0261 is a symbol, and the letter g on a keyboard is not.
         * A letter and its accent can be one character. This splits them, so U+00E3 becomes the letter a and a tilde.
         */
        public fun fromText(text: String): SpeechSound? {
            // At most two characters make a symbol, so longer text is never a sound.
            if (text.length > 2 * MAX_SYMBOLS) return null
            return listOf(text, splitAccents(text)).firstOrNull(::isSound)?.let(::SpeechSound)
        }

        private fun isSound(text: String) = text.length in 1..MAX_SYMBOLS && text.all { it in SYMBOLS }

        /** Splits each letter from its accents, but keeps a c and its cedilla together, because that is one symbol. */
        private fun splitAccents(text: String) =
            Normalizer.normalize(text, Normalizer.Form.NFD).replace(cedilla, "\u00E7$1")

        // Of the marks in the alphabet, only a tilde through the letter comes before a cedilla.
        private val cedilla = Regex("c(\u0334*)\u0327")
    }
}

/** Reads and writes a [SpeechSound] as its text. */
public object SpeechSoundSerializer : KSerializer<SpeechSound> by speechSounds

internal val speechSounds =
    TextSerializer(
        "SpeechSound",
        "a speech sound of one to eight symbols",
        SpeechSound::fromText,
        SpeechSound::text,
    )

// Adapted from The Unicode Cookbook for Linguists. See THIRD-PARTY-NOTICES.txt.
private const val SYMBOLS =
    // Consonants.
    "b\u0299\u0253c\u00E7\u0255d\u00F0\u0256\u0257f\u0261\u0262\u0260\u029B\u0263h\u0127\u029C\u0266" +
        "\u0267\u0265j\u029D\u025F\u0284kl\u029F\u026C\u026D\u026E\u028Em\u0271n\u0274\u0272\u0273\u014Bp" +
        "\u0278qr\u0280\u0279\u027A\u027B\u027D\u027E\u0281s\u0282\u0283t\u0288\u0270v\u028B\u2C71w\u028D" +
        "xz\u0290\u0291\u0292\u0294\u0295\u02A1\u02A2\u01C0\u01C1\u01C2\u01C3\u0298\u03B2\u03B8\u03C7" +
        // Vowels.
        "a\u00E6\u0250\u0251\u0252e\u0259\u025B\u0258\u025C\u025E\u0264i\u026A\u0268o\u00F8\u0153\u0276" +
        "\u0254\u0275u\u0289\u026F\u028A\u028Cy\u028F" +
        // Marks that change a sound.
        "\u0334\u033C\u032A\u033B\u033A\u031F\u0320\u031D\u031E\u0318\u0319\u031C\u0339\u032C\u0325\u0330" +
        "\u0324\u0329\u032F\u0303\u0308\u033D\u031A\u02DE\u02E1\u207F\u02B7\u02B2\u02E0\u02E4\u02B0" +
        // Stress, length, tone and breaks.
        "\u0306\u02D0\u02D1\u02C8\u02CC\u02E5\u02E6\u02E7\u02E8\u02E9\uA71B\uA71C\u2191\u2193\u2197\u2198" +
        ".|\u2016\u203F" +
        // The ejective mark, the tie bar and the word break.
        "\u02BC\u0361 "
