package me.ash.reader.brief.documents

/**
 * Lede (owner, 25 Dec, notices from government sites): state offices still type much of their Hindi in Kruti Dev or
 * DevLys, fonts from before Unicode that draw Hindi shapes in place of English letters. Such a PDF looks right on its
 * pages, but its words are "jktLFkku yksd lsok vk;ksx": 13 of 16 papers on one recruitment board's front page. Read aloud, summed up or
 * translated, that is nonsense. Here such stretches are found by their letters alone (a PDF hands over its words
 * without their fonts) and turned into real Hindi: "राजस्थान लोक सेवा आयोग". English and real Hindi stay as they are.
 */
object OldHindi {
    private const val HALF = '्'
    private const val NUKTA = '़'

    /** Stand-ins until the word is whole: the short i is typed before its letters, the r on top after them. */
    private const val SHORT_I = '\uE001'
    private const val TOP_R = '\uE002'

    /** What is typed, and what it draws. A half letter ends in "्"; a "k" after it makes it whole. */
    private const val KEYS = """
        v अ  vk आ  vkW ऑ  v‚ ऑ  vks ओ  vkS औ  b इ  bZ ई  Ã ई  m उ  Å ऊ  , ए  ,s ऐ  _ ऋ
        k ा  h ी  q ु  w ू  ` ृ  s े  S ै  ks ो  kS ौ  kW ॉ  ‚ ॉ  W ॅ  a ं  ¡ ँ  È ीं
        d क  D क्  [ ख्  x ग  X ग्  ? घ्  Ä घ  ³ ङ  p च  P च्  N छ  t ज  T ज्  > झ  ÷ झ्  Ö झ्  ¥ ञ
        V ट  B ठ  M ड  < ढ  . ण्  r त  R त्  F थ्  n द  / ध्  è ध्  Ë ध्  u न  U न्
        i प  I प्  Q फ  ¶ फ्  c ब  C ब्  H भ्  Ò भ  e म  E म्
        ; य  ¸ य्  j र  y ल  Y ल्  G ळ  o व  O व्  ' श्  ‘ श्  ’ श्  Ü श्  " ष्  “ ष्  ” ष्  l स  L स्  g ह  º ह्
        { क्ष्  = त्र  « त्र्  K ज्ञ  J श्र  ) द्ध  } द्व  | द्य  Ø क्र  Ý फ्र  ç प्र  Á प्र  æ द्र  # रु  : रू
        Ù त्त्  ä क्त  – दृ  — कृ  Ñ कृ  é न्न  ™ न्न्  à ह्न  á ह्य  â हृ  ã ह्म  í द्द  Ì द्द  ê ट्ट  Í ट्ट  ë ट्ठ  Î ट्ठ
        ì ड्ड  Ï ड्ड  ï ड्ढ  Ô ड्ढ  î ्य  Ó ्य  ª ्र  z ्र  ô क्क  ~ ्  ñ ॰  Œ ॰
        å ०  ƒ १  „ २  … ३  † ४  ‡ ५  ˆ ६  ‰ ७  Š ८  ‹ ९
        ] ,  A ।  & -  @ /  ¼ (  ½ )  ^ ‘  * ’  Þ “  ß ”  ( ;  ¿ {  À }  ¾ =  \ ?  $ +  - .
    """
    private val shapes: Map<String, String> by lazy { KEYS.trim().split(Regex("\\s+")).chunked(2).associate { (key, shape) -> key to shape } }

    private val typeable: Set<Char> by lazy { shapes.keys.flatMapTo(HashSet()) { it.toList() } }

    private const val LETTER = "[\\u0915-\\u0939]\u093C?"
    private const val LETTERS = "(?:$LETTER\u094D)*$LETTER"
    private val shortI = Regex("$SHORT_I($LETTERS)")
    private val topR = Regex("($LETTERS[\\u093E-\\u094C\\u0901-\\u0903]*)$TOP_R")
    private val lateNukta = Regex("([\\u093E-\\u094C]+)\u093C")
    /** "xqzi" is typed vowel first: "गु्रप" is meant to be "ग्रुप". */
    private val lateR = Regex("([\\u093E-\\u094C]+)(\u094D\u0930)")
    private val earlyDot = Regex("([\\u0901\\u0902])([\\u093E-\\u094C])")
    private val VISARGA = setOf("अत", "पुन", "प्राय", "स्वत", "मुख्यत", "सामान्यत", "विशेषत", "पूर्णत", "अन्तत", "अंतत", "क्रमश", "शब्दश")

    /**
     * The 240 pairs of letters that tell such typing from other languages, and those that speak against it, most telling
     * first ("0" is a word's edge). Learnt from 16,000 words of Hindi news typed back into these fonts and 580,000 words of
     * English, French, German, Spanish and other pages. Checked on 81 papers: 99.8 of 100 such words are found.
     */
    private const val FOR = ";kks'kkjj0vkk0kkdk0çjk[kHk/kk;bZ0lku0f;0h0u00vykkWZ0kZjhFkkbfjekkfkSuksagkky.k0,0'\"k{kM+djoklkVhkdsV0js'h;kx0;Vkf/+ktksx" +
        "Vªqjxkk,fufM0xpkh,vf,lMhjsu;y;0[;wlhkqXjVjyh;Zsjf'çfrksMfdçkV0?k\"V<+,efnaxfxLFj.0yfpkouhkrsft+LrVs;quqaVlqihkhqfÙkZvkgjd" +
        "jr,alZka=kMkZdgj;efrfgU;kL|kaMxjfyfV;jikoZQkO;kV0?¡0k+x0+hcjqy,0LVfLg#a=ija/iqVZjgs;aZhVk\"Q+xssZf[kn,uj;gqªkSjk.rhLdkcr;" +
        "fØtqZjhZk/ZrM;ljkFfc=h+0rjªhçnh{ktk¡klo|,p=0lE\"B[;Nk;dR;RlfH/;0Q;uc<xh+sbVç's[iwØeD;qa,dwVfFsgF;;rxZgSqd~lkM,yZ,KkSfi=vu"
    private const val AGAINST = "ti0Seroneniontin0Angitreteic0s0aatha0Pra0Casritacocemee0liom0Eorarn0ssannaroalemt0ndecnineciames0RCode0Getedvert0Itom0iv" +
        "ie0Tst..ismaditrshmpel0Wnc0Bseilpeimabg00.urIn.-oc0DllPrctlermowov0h0wpaDeumolttiaee-asioppoe-beRe-0ouPaCaotprgilopl0Kmm" +
        "utayhiepgehe0FptT0A0MeavagibakffunI0ChC0NomoMambrnryogfadoupaiexviSeDircizAnidno/0n-t-ExTr'slpfihobinnireiobAcauf0Stiplt" +
        "piLaAdTeze0OcrrvD0evICIIFi,,-/rlppphHe-bccubmsooNeE0RaHoHasp-rbrDaP0ShxpPeweGrEnScrr.0r-wsINMi//AlAT-IESF0bsnvERGePoAsIS"
    private val typical: Set<String> by lazy { FOR.chunked(2).toHashSet() }
    private val foreign: Set<String> by lazy { AGAINST.chunked(2).toHashSet() }

    /** The commonest little words (के, की, में, है …), too short for their pairs to say much. */
    private val little = "ds dh dk dks esa ls gS gSa gSA gS] ij vkSj }kjk fd;k fd;s gsrq ,oa dj ugha fy, ;k rFkk vFkok fd bl ml ;g rd".split(' ').toHashSet()
    /** Short English words that are no Hindi ones; "us", "in" and "can" are ("ने", "पद", "बंद"). */
    private val english = "a an the of for by to and or if is are was has be it its he we you our my no not but so on at as all any one may who new per via am pm".split(' ').toHashSet()

    private val signs = Regex("[&@¼½\\]\\\\*^]+")
    private val shape = Regex("[¼½]|\\p{L}[\\[;{|`~]\\p{L}|[HF]k|(?:^|\\p{L})['’/.\"?\\[{]k")
    private val address = Regex("(?i)www\\.|https?:|@[\\w.-]+\\.\\w|\\.(?:com|org|net|gov|nic|edu|in|pdf|html?)\\b")
    private val wholeAddress = Regex("https?://[^\\s¼½]+|www\\.[^\\s¼½]+|[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+)+")
    /** "(ii)", "IV", and the "P" of "*P*": no Hindi word is a single half letter. */
    private val roman = Regex("\\(?[ivxIVX]{2,4}[).]*|\\([ivxIVX]\\)|[B-Z]")
    private val capitals = Regex("\\W*(?:[A-Z]\\.?){2,}[a-z]?\\W*")
    private val odd = Regex("\\p{Ll}\\p{Lu}|\\p{L}[;%\\[{|`~]")
    private val letters = Regex("\\p{L}")
    private val word = Regex("\\S+")

    /** How much a word's pairs speak for (above 0) or against such typing. */
    private fun pairs(part: String): Int {
        val w = "0" + part.filterNot(Char::isDigit) + "0"
        var sum = 0
        for (i in 0 until w.length - 1) { val p = w.substring(i, i + 2); if (p in typical) sum++ else if (p in foreign) sum-- }
        return sum.coerceIn(-5, 6)
    }

    private fun parts(typed: String) = typed.split(signs).filter { letters.containsMatchIn(it) }

    private fun evidence(typed: String): Double {
        if (typed in little) return 6.0
        // Another script, or the scraps of a font that never said which letters it draws.
        if (typed.any { it.code > 255 && it !in typeable && it !in "•●€" }) return -6.0
        if (address.containsMatchIn(typed)) return -1.0
        if (!letters.containsMatchIn(typed)) return 0.0
        var sum = 0.0
        for (part in parts(typed)) {
            if (capitals.matches(part)) { sum -= 2; continue }
            // "gSA": the full stop is an "A".
            val stopped = part.length > 2 && part.endsWith('A')
            val bare = if (stopped) part.dropLast(1) else part
            sum += (if (bare in little) 6 else pairs(bare)) + (if (stopped) 1.0 else 0.0) + (if (shape.containsMatchIn(part)) 2.5 else 0.0)
        }
        return sum.coerceIn(-6.0, 9.0) + if ('¼' in typed || '½' in typed) 2 else 0
    }

    /** English that stands in the middle of such a stretch: an address, an office's initials, "Objective". */
    private fun isEnglish(part: String): Boolean {
        val bare = part.trim('.', ',', ':', ';', '-', '\'', '"', '(', ')', '“', '”', '‘', '’')
        return address.containsMatchIn(part) || capitals.matches(part) || roman.matches(part) || bare in english || (bare.length > 1 && bare.replaceFirstChar(Char::lowercase) in english) || (bare.length >= 4 && pairs(bare) <= -2 && !shape.containsMatchIn(part))
    }

    /** What it costs to change over between the two, in [evidence]: one odd word doesn't make a stretch. */
    private const val CHANGE = 4.0
    private const val ENOUGH = 10.0

    /** [text] with every stretch typed in such a font turned into real Hindi. */
    fun mended(text: String): String {
        val first = Course(text)
        if (first.stretches.isEmpty()) return text
        val whole = first.joined()
        val course = if (whole == text) first else Course(whole)
        val out = StringBuilder()
        var done = 0
        for (stretch in course.stretches) for (k in stretch) {
            val at = course.words[k]
            out.append(whole.substring(done, at.range.first).replace(bracket, ::bracketed)).append(turned(at.value))
            done = at.range.last + 1
        }
        return out.append(whole.substring(done).replace(bracket, ::bracketed)).toString()
    }

    /** Its brackets around English words: "¼Objective Type½". */
    private val bracket = Regex("¼(?=\\p{L})|(?<=[\\p{L}.])½")
    private fun bracketed(sign: MatchResult) = if (sign.value == "¼") "(" else ")"

    /** The likeliest course through a text's words, plain or old, each word speaking for one of them. */
    private class Course(private val text: String) {
        val words = word.findAll(text).toList()
        val stretches: List<IntRange>

        init {
            val say = DoubleArray(words.size) { evidence(words[it].value) }
            val found = mutableListOf<IntRange>()
            if (say.any { it >= 5 }) {
                val fromPlain = Array(2) { BooleanArray(words.size) }
                var plain = 0.0
                var old = -CHANGE
                for (i in words.indices) {
                    fromPlain[0][i] = plain >= old - CHANGE
                    fromPlain[1][i] = plain - CHANGE > old
                    val p = maxOf(plain, old - CHANGE) - say[i]
                    old = maxOf(old, plain - CHANGE) + say[i]
                    plain = p
                }
                var now = old > plain
                var last = words.size
                for (i in words.indices.reversed()) {
                    val before = !fromPlain[if (now) 1 else 0][i]
                    if (now && (i == 0 || !before)) found.add(0, i until last)
                    if (!now) last = i
                    now = before
                }
            }
            // A stretch has to say enough for itself, or stand in a paper that is full of them.
            val worth = found.map { s -> s.sumOf { say[it] } }
            val sure = if (worth.sum() >= 4 * ENOUGH) found else found.filterIndexed { n, _ -> worth[n] >= ENOUGH }
            stretches = sure.mapIndexed { n, s -> fromLineStart(s.first, after = sure.getOrNull(n - 1)?.last ?: -1, say)..s.last }
        }

        /** "izk;% i wN s tkus okys": what leads to a stretch on its own line belongs to it, unless it reads like something else. */
        private fun fromLineStart(first: Int, after: Int, say: DoubleArray): Int {
            var start = first
            while (start - 1 > after && text.substring(words[start - 1].range.last, words[start].range.first).none { it == '\n' || it == '\r' }) start--
            val lead = start until first
            return if (lead.all { say[it] > -2 && !isEnglish(words[it].value) } && lead.any { odd.containsMatchIn(words[it].value) }) start else first
        }

        /** A PDF's reader sees gaps where there are none ("dkWy st", "g SA"): no word starts with a vowel's sign, or ends in half a letter. */
        fun joined(): String {
            val near = BooleanArray(words.size)
            val inside = BooleanArray(words.size) // both this word and the one before it
            for (s in stretches) {
                for (i in maxOf(0, s.first - 2)..minOf(words.lastIndex, s.last + 2)) near[i] = true
                for (i in s.first + 1..s.last) inside[i] = true
            }
            val out = StringBuilder()
            var done = 0
            var before = ""
            words.forEachIndexed { i, w ->
                val gap = text.substring(done, w.range.first)
                val whole = before + w.value
                val ended = i == 0 || before.last() in "A]½*" // a full stop, a comma, a bracket
                val broken = (w.value[0] in "khqwsSaWZz`~+¡‚îª" && !ended && !isEnglish(before) && (w.value.length == 1 || !isEnglish(w.value) || (evidence(before) < 2 && evidence(whole) >= 5))) || (i > 0 && before.last() in "fDXPTRFUICHEYOL{[/" && !isEnglish(before))
                // Where a stretch begins or ends, the two together have to look more like it than each by itself.
                val fits = inside[i] || evidence(whole).let { it >= 5 || (evidence(before) >= 2 && it >= maxOf(0.0, evidence(before) + evidence(w.value) + 1)) }
                val apart = i == 0 || !broken || '\n' in gap || '\r' in gap || !near[i] || !near[i - 1] || !fits
                if (apart) out.append(gap)
                out.append(w.value)
                before = if (apart) w.value else whole
                done = w.range.last + 1
            }
            return out.append(text, done, text.length).toString()
        }
    }

    private fun turned(typed: String): String {
        wholeAddress.find(typed)?.let { a ->
            val (before, after) = typed.substring(0, a.range.first) to typed.substring(a.range.last + 1)
            return (if (before.isEmpty()) "" else turned(before)) + a.value + (if (after.isEmpty()) "" else turned(after))
        }
        val says = parts(typed)
        if (says.isNotEmpty() && says.all(::isEnglish)) return typed.replace('¼', '(').replace('½', ')').replace('^', '‘').replace('*', '’')
        val out = StringBuilder()
        var done = 0
        for (sign in signs.findAll(typed)) { out.append(part(typed.substring(done, sign.range.first))).append(numbers(sign.value)); done = sign.range.last + 1 }
        return out.append(part(typed.substring(done))).toString()
    }

    private fun part(typed: String): String = when {
        typed.length > 1 && typed.endsWith('A') && !isEnglish(typed) -> word(typed.dropLast(1)) + "।"
        letters.containsMatchIn(typed) && isEnglish(typed) -> typed
        // Its own brackets are "¼" and "½": these came from another font, around such a word.
        typed.startsWith('(') && ')' in typed -> "(" + word(typed.substring(1).substringBeforeLast(')')) + ")" + word(typed.substringAfterLast(')'))
        else -> word(typed)
    }

    /** One word typed in such a font. */
    internal fun word(typed: String): String {
        if (typed.none { it.isLetter() || it in "[;{" }) return numbers(typed)
        val out = StringBuilder()
        var i = 0
        while (i < typed.length) {
            val c = typed[i]
            val next = typed.getOrNull(i + 1)
            val between = typed.getOrNull(i - 1)?.isDigit() == true && next?.isDigit() == true
            if (c == 'k' && out.endsWith(HALF)) { out.setLength(out.length - 1); i++; continue }
            if (c == '+') { if (out.endsWith(HALF)) out.insert(out.length - 1, NUKTA) else out.append(NUKTA); i++; continue }
            val plain = when (c) {
                'f' -> SHORT_I
                'Z' -> TOP_R
                '%' -> if (next?.isLetter() == true || out.toString() in VISARGA) 'ः' else ':'
                // Between numbers, or with nothing after it to join, a sign is only a sign.
                ',', '/', ':', '.' -> if (between || (next == null && c != ',') || (next != null && !next.isLetter() && c != ',' && next !in "[;{'\"’")) c else null
                '\'', '"', '?', '’', '”', '“', '‘' -> if (next == null || !(next.isLetter() || next in ";[{")) c else null
                '-' -> if (out.endsWith(':')) c else null // ":-"
                '=', '(' -> if (typed.length == 1 || (c == '(' && i == 0)) c else null
                else -> null
            }
            if (plain != null) { out.append(plain); i++; continue }
            val key = (3 downTo 1).firstNotNullOfOrNull { n -> if (i + n <= typed.length) typed.substring(i, i + n).takeIf(shapes::containsKey) else null }
            out.append(key?.let(shapes::get) ?: c.toString())
            i += key?.length ?: 1
        }
        return out.toString()
            .replace(shortI, "$1ि").replace(SHORT_I, 'ि')
            .replace(lateNukta, "$NUKTA$1").replace(lateR, "$2$1")
            .replace(topR, "र्$1").replace(TOP_R.toString(), "र्")
            .replace("ाे", "ो").replace("ाै", "ौ").replace("ाॅ", "ॉ").replace("आॅ", "ऑ")
            .replace(earlyDot, "$2$1")
    }

    /** A number or a sign among such words: "11%59½" is "11:59)". */
    private fun numbers(typed: String): String = typed.mapIndexed { i, c ->
        when (c) { '-' -> if (typed.getOrNull(i - 1)?.isDigit() == true && typed.getOrNull(i + 1)?.isDigit() != false) '.' else c; '%' -> ':'; '@' -> '/'; '&' -> '-'; ']' -> ','; '¼' -> '('; '½' -> ')'; '\\' -> '?'; 'A' -> '।'; '^' -> '‘'; '*' -> '’'; else -> c }
    }.joinToString("")
}
