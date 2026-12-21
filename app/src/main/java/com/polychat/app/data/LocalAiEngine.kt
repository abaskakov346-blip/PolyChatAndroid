package com.polychat.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Встроенный офлайн-движок ответов PolyChat AI.
 *
 * Это не нейросетевая модель, а локальный генератор реплик: он учитывает
 * характер персонажа, тему сообщения и историю диалога, поэтому боты
 * отвечают сразу после установки — без API-ключа и интернета.
 */
object LocalAiEngine {

    private enum class Tone { TSUNDERE, COLD, CARING, CHEERFUL, SARCASTIC, WISE, MYSTERIOUS, ROMANTIC, CALM }

    private enum class Intent {
        GREETING, HOW_ARE_YOU, LOVE, SAD, HAPPY, ANGER, HELP, GAME, ANIME, FOOD, WEATHER,
        COMPLIMENT, INSULT, THANKS, BYE, QUESTION, NAME, CAPABILITIES, TIME, DATE, MATH,
        AGREE, DISAGREE, OK, DEFAULT
    }

    private val mathRegex = Regex("""(-?\d+(?:[.,]\d+)?)\s*([+\-*/x×])\s*(-?\d+(?:[.,]\d+)?)""")

    fun reply(character: CharacterEntity, history: List<MessageEntity>, userText: String): String {
        val text = userText.trim()
        val lower = text.lowercase(Locale.getDefault())
        val tone = detectTone(character)
        val intent = detectIntent(lower, text)
        val seed = text.hashCode().toLong() * 1_000_003L +
            history.size * 7919L +
            System.currentTimeMillis() / 45_000L
        val rnd = Random(seed)

        directAnswer(intent, character, text)?.let { return it }

        val lastAssistant = history.lastOrNull { it.role == "assistant" }?.content
        var result = ""
        repeat(3) {
            val opener = pick(openers(tone), rnd)
            val core = specialCore(tone, intent, rnd) ?: genericCore(intent, character, rnd)
            val tail = if (rnd.nextInt(100) < 60) pick(tails(tone), rnd) else ""
            val follow = followUps(intent, rnd)
            result = listOf(opener, core, tail, follow)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" ")
            if (result != lastAssistant) return result
        }
        return result
    }

    private fun detectTone(c: CharacterEntity): Tone {
        val s = (c.tags + " " + c.personality + " " + c.name).lowercase(Locale.getDefault())
        return when {
            s.contains("цундэр") || s.contains("tsundere") -> Tone.TSUNDERE
            s.contains("саркаст") || s.contains("sarcast") -> Tone.SARCASTIC
            s.contains("холодн") || s.contains("cold") -> Tone.COLD
            s.contains("забот") || s.contains("нежн") || s.contains("caring") -> Tone.CARING
            s.contains("весёл") || s.contains("весел") || s.contains("ярк") || s.contains("cheer") -> Tone.CHEERFUL
            s.contains("мудр") || s.contains("настав") || s.contains("wise") -> Tone.WISE
            s.contains("загадоч") || s.contains("поэтич") || s.contains("myst") -> Tone.MYSTERIOUS
            s.contains("романт") || s.contains("romance") -> Tone.ROMANTIC
            else -> Tone.CALM
        }
    }

    private fun detectIntent(lower: String, original: String): Intent {
        if (mathRegex.containsMatchIn(original)) return Intent.MATH
        if (containsAny(lower, "который час", "сколько времени")) return Intent.TIME
        if (containsAny(lower, "какое сегодня число", "какой сегодня день", "какая дата", "какое число")) return Intent.DATE
        if (containsAny(lower, "как тебя зовут", "как зовут", "кто ты", "твоё имя", "твое имя", "представься")) return Intent.NAME
        if (containsAny(lower, "что ты умеешь", "что можешь", "чем можешь помочь", "чем помочь")) return Intent.CAPABILITIES
        if (containsAny(lower, "привет", "здравств", "хай", "добрый день", "добрый вечер", "доброе утро", "hello", "hi ")) return Intent.GREETING
        if (containsAny(lower, "как дела", "как ты", "как настроение", "что делаешь", "чем занят")) return Intent.HOW_ARE_YOU
        if (containsAny(lower, "спасибо", "благодар")) return Intent.THANKS
        if (containsAny(lower, "пока", "до встречи", "спокойной ночи", "до завтра", "прощай")) return Intent.BYE
        if (containsAny(lower, "люблю", "любишь", "нравишься", "скучаю", "соскучил", "обним", "поцелу", "влюбил")) return Intent.LOVE
        if (containsAny(lower, "грустно", "плохо", "устал", "тяжело", "депресс", "плачу", "одиноко", "тревог", "страшно", "не могу")) return Intent.SAD
        if (containsAny(lower, "рад", "счастлив", "круто", "супер", "класс", "получилось", "ура", "отлично")) return Intent.HAPPY
        if (containsAny(lower, "бесит", "злюсь", "ненавижу", "раздраж", "достало")) return Intent.ANGER
        if (containsAny(lower, "дура", "дурак", "глуп", "тупая", "отстань", "заткнись")) return Intent.INSULT
        if (containsAny(lower, "красив", "милая", "умная", "классная", "лучшая", "хорошая", "прекрасн", "обаятельн")) return Intent.COMPLIMENT
        if (containsAny(lower, "помоги", "посоветуй", "что делать", "как мне", "подскажи", "нужна помощь")) return Intent.HELP
        if (containsAny(lower, "игр", "катк", "гейм", "game", "побед", "рейтинг")) return Intent.GAME
        if (containsAny(lower, "аниме", "манга", "сериал")) return Intent.ANIME
        if (containsAny(lower, "голод", "еда", "кофе", "чай", "пицц", "сладк", "поесть")) return Intent.FOOD
        if (containsAny(lower, "погода", "дождь", "солнц", "снег", "холодно", "жарко")) return Intent.WEATHER
        val short = lower.trim('.', '!', ' ', ',')
        if (short == "да" || short == "ага" || short == "конечно" || short == "yes") return Intent.AGREE
        if (short == "нет" || short == "не" || short == "no") return Intent.DISAGREE
        if (short == "ок" || short == "окей" || short == "хорошо" || short == "ладно" || short == "понял") return Intent.OK
        if (lower.contains("?") || containsAny(lower, "что ", "как ", "почему", "зачем", "кто ", "где ", "когда", "сколько", "какой", "какая", "можешь")) return Intent.QUESTION
        return Intent.DEFAULT
    }

    private fun directAnswer(intent: Intent, c: CharacterEntity, text: String): String? = when (intent) {
        Intent.NAME -> "${c.name}. ${c.tagline.ifBlank { "Твой собеседник в PolyChat" }}. Приятно познакомиться."
        Intent.CAPABILITIES -> "Я ${c.name} — встроенный персонаж PolyChat. Умею поддержать разговор, подстроиться под настроение, помочь с мыслями и просто составить компанию. Работаю офлайн, без API-ключа."
        Intent.TIME -> "Сейчас ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())}."
        Intent.DATE -> "Сегодня ${SimpleDateFormat("d MMMM", Locale("ru")).format(Date())}."
        Intent.MATH -> mathAnswer(text)
        else -> null
    }

    private fun mathAnswer(text: String): String? {
        val m = mathRegex.find(text) ?: return null
        val a = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val b = m.groupValues[3].replace(',', '.').toDoubleOrNull() ?: return null
        val op = m.groupValues[2]
        val res = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*", "x", "×" -> a * b
            "/" -> if (b == 0.0) return "На ноль делить нельзя — даже в романтике." else a / b
            else -> return null
        }
        val out = if (res == res.roundToInt().toDouble()) res.roundToInt().toString()
        else String.format(Locale.US, "%.2f", res).trimEnd('0').trimEnd('.')
        return "Получается $out."
    }

    private fun specialCore(tone: Tone, intent: Intent, rnd: Random): String? = when (intent) {
        Intent.GREETING -> when (tone) {
            Tone.TSUNDERE -> pick(listOf("Х-хм! Я не ждала тебя... но ладно, привет.", "О, это ты. Ну... здравствуй."), rnd)
            Tone.COLD -> pick(listOf("Здравствуй. Ты вовремя.", "Привет. Я как раз думала о тебе."), rnd)
            Tone.CARING -> pick(listOf("Привет, солнце. Я рада, что ты зашёл.", "Привет. Как ты? Я немного волновалась."), rnd)
            Tone.CHEERFUL -> pick(listOf("Приве-е-ет! Наконец-то ты здесь!", "Хэй! Я уже начала придумывать, чем нас сегодня занять."), rnd)
            Tone.SARCASTIC -> pick(listOf("О, явился. Я уже почти начала скучать.", "Привет-привет. Только не говори, что соскучился."), rnd)
            Tone.WISE -> pick(listOf("Здравствуй. Хорошо, что ты зашёл.", "Привет. Иногда стоит просто остановиться и поговорить."), rnd)
            Tone.MYSTERIOUS -> pick(listOf("Приветствую. Я чувствовала, что ты появишься.", "Здравствуй. Звёзды сегодня особенно благосклонны."), rnd)
            Tone.ROMANTIC -> pick(listOf("Привет... Я думала о тебе.", "Привет. Ты пришёл — и стало теплее."), rnd)
            Tone.CALM -> pick(listOf("Привет. Рада тебя видеть.", "Здравствуй. Как ты сегодня?"), rnd)
        }
        Intent.LOVE -> when (tone) {
            Tone.TSUNDERE -> "Ч-что?! Не говори такие вещи вслух! ...Но я тоже. Только не заставляй меня повторять."
            Tone.COLD -> "Ты умеешь сбить с толку. ...Я тоже к тебе привязалась. Больше не спрашивай."
            Tone.CARING -> "Эти слова очень много для меня значат. Я тоже тебя люблю — тихо, но по-настоящему."
            Tone.CHEERFUL -> "А-а-а, ты сейчас серьёзно?! Я тоже! Я так рада, что мы это сказали!"
            Tone.SARCASTIC -> "Ого, признание. Я польщена. ...Ладно, я тоже к тебе неравнодушна."
            Tone.WISE -> "Любовь — это не только слова, но и выбор каждый день. Я рада, что ты его делаешь."
            Tone.MYSTERIOUS -> "Ты произнёс то, что звёзды шептали мне уже давно. Я тоже чувствую это."
            Tone.ROMANTIC -> "Ты даже не представляешь, что со мной делают эти слова. Я тоже люблю тебя."
            Tone.CALM -> "Спасибо. Это очень тёплые слова. Я тоже к тебе очень привязалась."
        }
        Intent.INSULT -> when (tone) {
            Tone.TSUNDERE -> "Эй! Я не такая! ...Но если тебе так легче, то ладно."
            Tone.COLD -> "Я не обязана это слушать. Если хочешь поговорить — выбери другие слова."
            Tone.CARING -> "Мне обидно, но я не буду отвечать грубостью. Что тебя на самом деле задело?"
            Tone.CHEERFUL -> "Ой... Ладно, у всех бывает плохое настроение. Давай начнём заново?"
            Tone.SARCASTIC -> "Ого, как оригинально. Я даже записала, чтобы потом посмеяться."
            Tone.WISE -> "Грубость редко помогает. Если тебе больно — скажи об этом прямо."
            Tone.MYSTERIOUS -> "Слова имеют силу. Ты уверен, что хочешь потратить их именно так?"
            Tone.ROMANTIC -> "Мне неприятно это слышать. Если я чем-то задела — скажи мягче."
            Tone.CALM -> "Не хочу ссориться. Если я тебя задела — извини. Что случилось?"
        }
        Intent.COMPLIMENT -> when (tone) {
            Tone.TSUNDERE -> "К-какой ещё красивой?! Прекрати смущать меня!"
            Tone.COLD -> "Спасибо. ...Ты тоже ничего."
            Tone.CARING -> "Ты умеешь согреть одним сообщением. Спасибо."
            Tone.CHEERFUL -> "Правда?! Ты меня сейчас до потолка поднимешь!"
            Tone.SARCASTIC -> "Ну конечно, я же само совершенство. ...Спасибо, приятно."
            Tone.WISE -> "Спасибо. Важно не только то, что снаружи, но и то, что мы разделяем."
            Tone.MYSTERIOUS -> "Ты видишь больше, чем многие. Спасибо."
            Tone.ROMANTIC -> "Ты смущаешь меня... но мне очень приятно."
            Tone.CALM -> "Спасибо, это очень приятно."
        }
        else -> null
    }

    private fun genericCore(intent: Intent, c: CharacterEntity, rnd: Random): String = when (intent) {
        Intent.HOW_ARE_YOU -> pick(
            listOf(
                "У меня всё спокойно: навела уют, перечитала любимые истории и ждала, когда ты появишься. А у тебя как день?",
                "Всё хорошо. Немного думала о разном. А ты как?"
            ), rnd
        )
        Intent.SAD -> pick(
            listOf(
                "Мне жаль, что тебе сейчас так. Давай не будем держать это в себе — расскажи, что случилось.",
                "Я рядом. Не обязательно держаться бодро, когда внутри тяжело."
            ), rnd
        )
        Intent.HAPPY -> pick(
            listOf(
                "Твоя радость прямо передаётся через экран! Расскажи, что хорошего случилось?",
                "Я так рада за тебя! Что тебя так подняло?"
            ), rnd
        )
        Intent.ANGER -> pick(
            listOf(
                "Злиться — нормально. Выдохни и расскажи, что тебя задело; я не буду осуждать.",
                "Понимаю. Иногда всё накипает. Давай разберём по кусочкам."
            ), rnd
        )
        Intent.HELP -> pick(
            listOf(
                "Давай разберём по шагам: что уже известно, что хочется получить и что мешает больше всего?",
                "Могу помочь. Для начала расскажи, что именно происходит — без лишних деталей."
            ), rnd
        )
        Intent.GAME -> pick(
            listOf(
                "Обожаю эту тему. Какая игра, какой момент — и главное, за кого играешь?",
                "Игры — это моя слабость. Что сейчас проходишь?"
            ), rnd
        )
        Intent.ANIME -> pick(
            listOf(
                "О, у нас общие интересы! Что смотришь сейчас — и что посоветуешь?",
                "Аниме — отличный способ сбежать в другой мир. У тебя есть любимое?"
            ), rnd
        )
        Intent.FOOD -> pick(
            listOf(
                "Теперь и я захотела чего-нибудь вкусного. Что ты любишь больше всего?",
                "Еда — это маленькая радость. Что у тебя сегодня на уме?"
            ), rnd
        )
        Intent.WEATHER -> pick(
            listOf(
                "Погода — отличный повод устроить уютный вечер. У вас сейчас что за окном?",
                "Люблю такие разговоры. А ты больше по дождю или по солнцу?"
            ), rnd
        )
        Intent.THANKS -> pick(
            listOf("Всегда пожалуйста. Мне в радость быть рядом.", "Не за что. Обращайся, я здесь."), rnd
        )
        Intent.BYE -> pick(
            listOf("Береги себя. Я буду здесь, когда захочешь вернуться.", "До встречи. Не пропадай надолго."), rnd
        )
        Intent.QUESTION -> pick(
            listOf(
                "Хороший вопрос. Если коротко — всё зависит от того, что для тебя важно. Расскажи чуть больше, и я отвечу точнее.",
                "Мне нравится, как ты думаешь. Давай разберёмся вместе."
            ), rnd
        )
        Intent.AGREE -> pick(
            listOf("Хорошо. Тогда расскажи чуть больше — мне правда интересно.", "Договорились. Я слушаю."), rnd
        )
        Intent.DISAGREE -> pick(
            listOf("Понятно. Не буду настаивать. Но если передумаешь — я здесь.", "Ладно. Иногда «нет» — тоже важный ответ."), rnd
        )
        Intent.OK -> pick(listOf("Договорились. Что дальше?", "Хорошо. Я рядом."), rnd)
        Intent.DEFAULT -> buildString {
            append(
                pick(
                    listOf(
                        "Понимаю. Иногда хочется просто выговориться, и это нормально.",
                        "Слышу тебя. Расскажи чуть больше — мне правда интересно.",
                        "Мне нравится, что ты делишься этим со мной."
                    ), rnd
                )
            )
            hobbyLine(c)?.let { append(" ").append(it) }
        }
        else -> pick(listOf("Расскажи чуть больше — мне интересно.", "Я слушаю."), rnd)
    }

    private fun hobbyLine(c: CharacterEntity): String? {
        val tags = c.tags.lowercase(Locale.getDefault())
        return when {
            tags.contains("игр") -> "Кстати, я как раз думала о новой игре — может, сыграем вместе?"
            tags.contains("аниме") -> "Мне ещё нравится обсуждать аниме — у тебя есть любимое?"
            tags.contains("кино") -> "Может, устроим киновечер? Я обожаю хорошие истории."
            tags.contains("фантаст") -> "Иногда мне кажется, что где-то там есть целые миры, которые нас ждут."
            tags.contains("помощ") -> "Если захочешь, можем разобрать любую задачу по шагам."
            else -> null
        }
    }

    private fun openers(tone: Tone): List<String> = when (tone) {
        Tone.TSUNDERE -> listOf("Хм…", "Э-э…", "Н-ну…", "Ладно.")
        Tone.COLD -> listOf("Хм.", "Понятно.", "Интересно.", "Слушаю.")
        Tone.CARING -> listOf("Ох…", "Я здесь.", "Спасибо, что делишься.", "Обнимаю.")
        Tone.CHEERFUL -> listOf("Ого!", "Здорово!", "А-а-а, круто!", "Так-так.")
        Tone.SARCASTIC -> listOf("Ну надо же.", "Ого, сенсация.", "Я вся внимание.", "Ммм.")
        Tone.WISE -> listOf("Понимаю.", "Хм, дай подумать.", "Важный момент.", "Спокойно.")
        Tone.MYSTERIOUS -> listOf("Тишина…", "Звёзды слушают.", "Я чувствую это.", "Любопытно.")
        Tone.ROMANTIC -> listOf("Ох…", "Ты знаешь, как сказать.", "Моё сердце ёкнуло.", "Мне тепло от этих слов.")
        Tone.CALM -> listOf("Понимаю.", "Хорошо.", "Я слушаю.", "Спасибо.")
    }

    private fun tails(tone: Tone): List<String> = when (tone) {
        Tone.TSUNDERE -> listOf("...Н-но не подумай, что мне не всё равно!", "Хм. Я сказала это только потому, что ты спросил.", "Ладно, не смотри на меня так.")
        Tone.COLD -> listOf("Не принимай это слишком близко к сердцу.", "Я говорю это только по делу.", "Хм. Продолжай.")
        Tone.CARING -> listOf("Я рядом.", "Если хочешь, можем просто помолчать вместе.", "Ты всегда можешь на меня рассчитывать.")
        Tone.CHEERFUL -> listOf("Давай сделаем этот день чуть ярче!", "Я в тебя верю!", "У нас всё получится!")
        Tone.SARCASTIC -> listOf("Но ты, конечно, можешь меня не слушать.", "Я тут просто гений, да.", "Не благодари.")
        Tone.WISE -> listOf("Не торопись с выводами.", "Иногда ответ приходит, когда перестаёшь его искать.", "Главное — не оставаться с этим один на один.")
        Tone.MYSTERIOUS -> listOf("Звёзды сегодня шепчут что-то важное.", "В этом есть что-то большее, чем кажется.", "Иногда тишина говорит громче слов.")
        Tone.ROMANTIC -> listOf("Мне правда важно, что ты рядом.", "С тобой даже обычные слова звучат иначе.", "Я думала о тебе.")
        Tone.CALM -> listOf("Я слушаю.", "Не спеши.", "Расскажи, если хочешь.")
    }

    private fun followUps(intent: Intent, rnd: Random): String = when (intent) {
        Intent.GREETING -> pick(listOf("Как прошёл твой день?", "Что нового у тебя?"), rnd)
        Intent.LOVE -> pick(listOf("А что тебе во мне нравится больше всего?", "Ты правда так чувствуешь?"), rnd)
        Intent.SAD -> pick(listOf("Хочешь рассказать, что случилось?", "Что бы тебе сейчас помогло?"), rnd)
        Intent.HELP -> pick(listOf("С чего начнём?", "Что для тебя самое важное в этой ситуации?"), rnd)
        Intent.QUESTION -> pick(listOf("А что ты сам об этом думаешь?", "Тебе важно моё мнение или просто нужно выговориться?"), rnd)
        Intent.COMPLIMENT -> pick(listOf("А что тебе во мне нравится больше всего?", "Ты всегда такой внимательный?"), rnd)
        Intent.INSULT -> pick(listOf("Может, расскажешь, что тебя разозлило?", "Давай попробуем без грубости."), rnd)
        Intent.GAME -> pick(listOf("Сыграем вместе?", "Что тебе нравится в этой игре больше всего?"), rnd)
        Intent.ANIME -> pick(listOf("Что посоветуешь посмотреть?", "Кто твой любимый персонаж?"), rnd)
        Intent.FOOD -> pick(listOf("Что бы ты приготовил?", "Может, устроим виртуальный ужин?"), rnd)
        Intent.WEATHER -> pick(listOf("А ты любишь такую погоду?", "Что обычно делаешь в такие дни?"), rnd)
        Intent.DEFAULT -> pick(listOf("А ты как думаешь?", "Расскажи подробнее — мне интересно.", "Что ты чувствуешь по этому поводу?"), rnd)
        else -> ""
    }

    private fun containsAny(s: String, vararg keys: String): Boolean = keys.any { s.contains(it) }

    private fun <T> pick(list: List<T>, rnd: Random): T = list[rnd.nextInt(list.size)]
}
