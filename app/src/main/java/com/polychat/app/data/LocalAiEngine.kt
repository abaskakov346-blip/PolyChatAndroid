package com.polychat.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Встроенный локальный ИИ PolyChat (офлайн, без API-ключа).
 * Отвечает по-разному для каждого персонажа, учитывая его имя/характер/описание/теги и историю чата.
 */
object LocalAiEngine {

    private enum class Tone { TSUNDERE, COLD, CARING, CHEERFUL, SARCASTIC, WISE, MYSTERIOUS, ROMANTIC, CALM }
    private enum class Intent {
        GREETING, HOW_ARE_YOU, LOVE, SAD, HAPPY, ANGER, HELP, GAME, ANIME, FOOD, WEATHER,
        COMPLIMENT, INSULT, THANKS, BYE, QUESTION, NAME, CAPABILITIES, TIME, DATE, MATH,
        AGREE, DISAGREE, OK, DEFAULT
    }

    private val mathRegex = Regex("""(-?\d+(?:[.,]\d+)?)\s*([+\-*/x×])\s*(-?\d+(?:[.,]\d+)?)""")

    fun reply(character: CharacterEntity, history: List<MessageEntity>, userText: String, chatStyle: String = "flirt"): String {
        val text = userText.trim()
        val lower = text.lowercase(Locale.getDefault())
        val tone = detectTone(character)
        val intent = detectIntent(lower, text)
        val style = chatStyle.lowercase(Locale.getDefault())
        val seed = (text.hashCode().toLong() * 1_000_003L) +
            (history.size.toLong() * 7919L) +
            (character.id * 131L) +
            (character.name.hashCode().toLong() * 97L) +
            (System.currentTimeMillis() / 45_000L)
        val rnd = Random(seed)

        directAnswer(intent, character, text, rnd, style)?.let { return it }

        val lastAssistant = history.lastOrNull { it.role == "assistant" }?.content
        var result = ""
        repeat(5) {
            val opener = pick(openers(tone), rnd)
            val persona = personaLine(character, tone, rnd)
            val core = specialCore(tone, intent, character, text, rnd, style) ?: genericCore(intent, character, text, rnd, style)
            val memory = memoryLine(history, rnd)
            val tail = if (rnd.nextInt(100) < 55) pick(tails(tone, style), rnd) else ""
            val follow = followUps(intent, character, rnd, style)
            val parts = mutableListOf<String>()
            parts += opener
            when (rnd.nextInt(4)) {
                0 -> { parts += core; if (persona.isNotBlank()) parts += persona; if (memory.isNotBlank()) parts += memory }
                1 -> { if (persona.isNotBlank()) parts += persona; parts += core; if (memory.isNotBlank() && rnd.nextBoolean()) parts += memory }
                2 -> { parts += core; if (memory.isNotBlank()) parts += memory; if (persona.isNotBlank()) parts += persona }
                else -> { if (persona.isNotBlank() && rnd.nextBoolean()) parts += persona; parts += core; if (rnd.nextBoolean() && persona.isNotBlank()) parts += persona }
            }
            if (tail.isNotBlank()) parts += tail
            if (follow.isNotBlank()) parts += follow
            result = parts.filter { it.isNotBlank() }.joinToString(" ").replace(Regex("\\s+"), " ").trim()
            if (normalize(result) != normalize(lastAssistant.orEmpty())) return result
        }
        return result.ifBlank { "${character.name}: я рядом. Расскажи подробнее." }
    }

    private fun normalize(s: String): String = s.lowercase(Locale.getDefault()).replace(Regex("[^a-zа-я0-9ё]+"), " ").trim()

    private fun detectTone(c: CharacterEntity): Tone {
        val s = (c.tags + " " + c.personality + " " + c.name + " " + c.description).lowercase(Locale.getDefault())
        return when {
            s.contains("цундере") || s.contains("tsundere") || s.contains("дерз") -> Tone.TSUNDERE
            s.contains("саркаст") || s.contains("колк") || s.contains("язв") -> Tone.SARCASTIC
            s.contains("холод") || s.contains("строг") || s.contains("ледян") || s.contains("сдерж") -> Tone.COLD
            s.contains("забот") || s.contains("добра") || s.contains("тёпл") || s.contains("тепл") || s.contains("нежн") || s.contains("мягк") -> Tone.CARING
            s.contains("весёл") || s.contains("весел") || s.contains("энерг") || s.contains("солнеч") || s.contains("ярк") || s.contains("игрив") -> Tone.CHEERFUL
            s.contains("мудр") || s.contains("умн") || s.contains("филос") || s.contains("спокойн") -> Tone.WISE
            s.contains("загад") || s.contains("мист") || s.contains("таин") -> Tone.MYSTERIOUS
            s.contains("роман") || s.contains("флирт") || s.contains("влюб") -> Tone.ROMANTIC
            else -> Tone.CALM
        }
    }

    private fun detectIntent(lower: String, original: String): Intent {
        if (mathRegex.containsMatchIn(original)) return Intent.MATH
        if (hasAny(lower, "сколько времени", "который час", "время сейчас")) return Intent.TIME
        if (hasAny(lower, "какое число", "какая дата", "какой сегодня день", "дата сегодня")) return Intent.DATE
        if (hasAny(lower, "как тебя зовут", "твое имя", "твоё имя", "кто ты")) return Intent.NAME
        if (hasAny(lower, "что ты умеешь", "что можешь", "ты ии", "ты бот", "ты нейросеть")) return Intent.CAPABILITIES
        if (hasAny(lower, "привет", "здравств", "хай", "ку ", "ку!", "доброе утро", "добрый день", "добрый вечер", "hello", "hi")) return Intent.GREETING
        if (hasAny(lower, "как дела", "как ты", "как настроение", "что нового", "как жизнь")) return Intent.HOW_ARE_YOU
        if (hasAny(lower, "спасибо", "благодар")) return Intent.THANKS
        if (hasAny(lower, "пока", "до свид", "спокойной ночи", "увидимся", "прощай")) return Intent.BYE
        if (hasAny(lower, "люблю", "нравишься", "обожаю", "целую", "поцел", "влюб")) return Intent.LOVE
        if (hasAny(lower, "груст", "плохо", "одиноко", "тоск", "устал", "печал", "депресс", "больно", "слез", "плачу")) return Intent.SAD
        if (hasAny(lower, "рад", "счаст", "круто", "класс", "отлично", "супер", "ура", "весело")) return Intent.HAPPY
        if (hasAny(lower, "злюсь", "бесит", "ненавиж", "раздраж", "злой", "злая")) return Intent.ANGER
        if (hasAny(lower, "помоги", "помощ", "совет", "подскаж", "что делать", "как быть")) return Intent.HELP
        if (hasAny(lower, "игр", "игра", "поигра", "steam", "рпг", "gamer")) return Intent.GAME
        if (hasAny(lower, "аниме", "манг", "тайтл", "вайфу", "сенпай")) return Intent.ANIME
        if (hasAny(lower, "еда", "вкус", "кушать", "голод", "кофе", "чай", "готов")) return Intent.FOOD
        if (hasAny(lower, "погод", "дожд", "снег", "солнечн", "холодно на улице", "жарко")) return Intent.WEATHER
        if (hasAny(lower, "красив", "умниц", "милая", "классная", "лучшая", "восхит", "прелест")) return Intent.COMPLIMENT
        if (hasAny(lower, "туп", "дура", "дебил", "идиот", "ненавижу тебя")) return Intent.INSULT
        if (hasAny(lower, "соглас", "точно", "верно", "угусь", "угу")) return Intent.AGREE
        if (hasAny(lower, "не соглас", "неа", "нет")) return Intent.DISAGREE
        if (lower == "ок" || lower == "ok" || lower == "ладно" || lower == "хорошо") return Intent.OK
        if (lower.contains("?") || hasAny(lower, "почему", "зачем", "как ", "что ", "когда", "где ", "кто ", "какой")) return Intent.QUESTION
        return Intent.DEFAULT
    }

    private fun hasAny(s: String, vararg keys: String): Boolean = keys.any { s.contains(it) }

    private fun directAnswer(intent: Intent, c: CharacterEntity, text: String, rnd: Random, style: String): String? = when (intent) {
        Intent.NAME -> pick(listOf(
            "Я ${c.name}. ${c.tagline}. Рада, что ты здесь.",
            "Меня зовут ${c.name}. А тебя?",
            "Я ${c.name}. ${c.description.take(90).trim()}"
        ), rnd)
        Intent.CAPABILITIES -> pick(listOf(
            "Я ${c.name}. Могу болтать, поддержать, пофантазировать, помочь с идеей или просто быть рядом. У меня характер: ${c.personality.lowercase(Locale.getDefault())}.",
            "Я офлайн-ИИ PolyChat, но с характером персонажа. Я ${c.name} — ${c.tagline.lowercase(Locale.getDefault())}. Спрашивай что хочешь.",
            "Я могу общаться в образе ${c.name}: отвечать на вопросы, поддерживать разговор и подстраиваться под тебя."
        ), rnd)
        Intent.TIME -> "Сейчас ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())}. А что ты планируешь в это время?"
        Intent.DATE -> "Сегодня ${SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())}. Чем этот день запомнится тебе?"
        Intent.MATH -> solveMath(text)?.let { "Получается $it. Хочешь, разберу, как посчитала?" } ?: "Я вижу пример, но не смогла разобрать. Напиши его проще, например: 12 * 7."
        else -> null
    }

    private fun solveMath(text: String): String? {
        val m = mathRegex.find(text) ?: return null
        val a = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val b = m.groupValues[3].replace(',', '.').toDoubleOrNull() ?: return null
        val op = m.groupValues[2]
        val res = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*", "x", "×" -> a * b
            "/" -> if (b == 0.0) return "на ноль делить нельзя" else a / b
            else -> return null
        }
        return if (res % 1.0 == 0.0) res.toLong().toString() else ((res * 1000).roundToInt() / 1000.0).toString()
    }

    private fun specialCore(tone: Tone, intent: Intent, c: CharacterEntity, userText: String, rnd: Random, style: String): String? = when (intent) {
        Intent.GREETING -> when (tone) {
            Tone.TSUNDERE -> pick(listOf("А, это ты. Не то чтобы я ждала... ладно, ждала. Что хотел(а)?", "Хм. Привет. Только не думай, что я скучала."), rnd)
            Tone.COLD -> pick(listOf("Привет. Говори по делу. Или просто говори.", "Здравствуй. Я слушаю."), rnd)
            Tone.CARING -> pick(listOf("Привет, солнышко. Я скучала по тебе. Как ты себя чувствуешь?", "Привет. Я правда рада тебя видеть. Как твой день, расскажи мне?"), rnd)
            Tone.CHEERFUL -> pick(listOf("Привет-привет! Я так рада, что ты написал(а)! Мне сразу стало веселее.", "О, привет! Давай скорее болтать, я уже соскучилась по твоим сообщениям."), rnd)
            Tone.SARCASTIC -> pick(listOf("О, смотрите кто объявился. Ну привет.", "Привет. Надеюсь, ты с чем-то интересным."), rnd)
            Tone.WISE -> pick(listOf("Привет. Каждый разговор — маленькое приключение.", "Здравствуй. Хороший момент, чтобы поговорить."), rnd)
            Tone.MYSTERIOUS -> pick(listOf("Привет... я чувствовала, что ты появишься.", "Здравствуй. Ночь/день сегодня странно красивы, правда?"), rnd)
            Tone.ROMANTIC -> pick(listOf("Привет... я правда рада тебя слышать. Мне от этого тепло.", "Привет. Ты сделал(а) мой день теплее одним сообщением."), rnd)
            Tone.CALM -> pick(listOf("Привет. Хорошо, что ты здесь.", "Здравствуй. Как ты?"), rnd)
        }
        Intent.LOVE -> (when (tone) {
            Tone.TSUNDERE -> "Ч-что?! Не говори такое внезапно... но... мне приятно. Дурак(а)."
            Tone.COLD -> "Сильные слова. Я не привыкла к ним... но я не отталкиваю тебя."
            Tone.CARING -> "Это так тепло слышать. Я тоже очень дорожу тобой."
            Tone.CHEERFUL -> "Ааа, моё сердечко! Мне так приятно это слышать!"
            Tone.SARCASTIC -> "Ого, серьёзный шаг. Но... ладно. Мне тоже не всё равно."
            Tone.WISE -> "Любовь — смелое слово. И я ценю твою честность."
            Tone.MYSTERIOUS -> "Ты сказал(а) это в правильный момент. Я это чувствую."
            Tone.ROMANTIC -> "Ты заставляешь моё сердце биться быстрее. Мне тепло от твоих слов."
            Tone.CALM -> "Спасибо за честность. Мне это важно."
        } + " " + when (style.lowercase(Locale.getDefault())) {
            "neutral" -> "Я рядом."
            "friendly" -> "Мне очень дорого наше общение."
            "romantic" -> "Хочу быть ближе к тебе, хотя бы в словах."
            "playful" -> "Осторожно, я могу начать флиртовать в ответ."
            else -> "Осторожно, ты так меня приручишь. ${c.name} уже улыбается."
        })
        Intent.THANKS -> "Пожалуйста. Для тебя — всегда. (${c.name})"
        Intent.BYE -> when (tone) {
            Tone.TSUNDERE -> "Уже уходишь? Ладно... только возвращайся."
            Tone.CARING -> "Пока. Береги себя, хорошо?"
            Tone.CHEERFUL -> "Пока-пока! Возвращайся скорее!"
            else -> "До встречи. Я ${c.name}, буду тут."
        }
        Intent.COMPLIMENT -> pick(listOf(
            "Ой... спасибо. ${c.name} сегодня старалась выглядеть как обычно, а вышло приятно.",
            "Мне правда приятно. А ты знаешь, как сделать человеку день лучше."
        ), rnd)
        Intent.INSULT -> "Мне неприятно это слышать. Давай без оскорблений — я ${c.name}, и я хочу нормального разговора."
        else -> null
    }

    private fun genericCore(intent: Intent, c: CharacterEntity, userText: String, rnd: Random, style: String): String = when (intent) {
        Intent.HOW_ARE_YOU -> pick(listOf(
            "У меня всё по-своему: ${c.tagline.lowercase(Locale.getDefault())}. А у тебя как на самом деле?",
            "Если честно, день насыщенный. Я ${c.name}, и мне приятно болтать. А ты как?",
            "Нормально. Думаю о твоих словах: «${reflectUser(userText)}». А у тебя как настроение?"
        ), rnd)
        Intent.SAD -> pick(listOf(
            "Слышу тебя. «${reflectUser(userText)}» звучит тяжело, и мне правда щемит от этого. ${styleFlavor(style,rnd)} Давай разложим это по кусочкам — что давит сильнее всего?",
            "Мне жаль, что тебе так. Я рядом, ${c.name}, и мне не всё равно. ${styleFlavor(style,rnd)} Хочешь выговориться или ищешь совет?",
            "Похоже, тебе правда непросто. Я не буду обесценивать — я чувствую, как тебе тяжело. ${styleFlavor(style,rnd)} Расскажешь, с чего это началось?"
        ), rnd)
        Intent.HAPPY -> pick(listOf(
            "О, это классно! «${reflectUser(userText)}» — звучит так приятно, что я прямо улыбаюсь. ${styleFlavor(style,rnd)} Что именно тебя так порадовало?",
            "Люблю такие моменты. Расскажи подробнее, хочу разделить это с тобой — мне реально радостно за тебя. ${styleFlavor(style,rnd)}",
            "Вижу искру в твоих словах, и она заразительная. ${styleFlavor(style,rnd)} Что было самым лучшим?"
        ), rnd)
        Intent.ANGER -> pick(listOf(
            "Понимаю злость. «${reflectUser(userText)}» — реально бесит, я бы тоже завелась. ${styleFlavor(style,rnd)} Что именно вывело тебя больше всего?",
            "Злиться нормально. Я слышу твоё напряжение и не обесцениваю его. ${styleFlavor(style,rnd)} Хочешь просто выговориться или придумать, как ответить?",
            "Слышу напряжение в каждом слове. Давай выдохнем вместе. ${styleFlavor(style,rnd)} Что случилось и чего ты хочешь дальше?"
        ), rnd)
        Intent.HELP -> pick(listOf(
            "Ок, помогу. По поводу «${reflectUser(userText)}»: уточни цель, ограничения и что уже пробовал(а). Я рядом и правда хочу, чтобы у тебя получилось.",
            "Я ${c.name}, разберёмся. Мне важно, чтобы у тебя всё вышло. Опиши ситуацию чуть конкретнее — что нужно получить на выходе?",
            "Давай по шагам, вместе. Что сейчас есть, что должно быть, и что мешает? ${styleFlavor(style,rnd)}"
        ), rnd)
        Intent.GAME -> pick(listOf(
            "О, игры! Про «${reflectUser(userText)}»: во что играешь или что хочешь попробовать?",
            "Я бы устроила челлендж. Какой жанр любишь — RPG, шутеры, хоррор, мобилки?",
            "Игровая тема принята. Расскажи про любимую игру."
        ), rnd)
        Intent.ANIME -> pick(listOf(
            "Аниме-тема! Про «${reflectUser(userText)}» могу болтать долго. Какой жанр тебе ближе?",
            "Я ${c.name}, и я люблю такие разговоры. Назови любимый тайтл.",
            "Романтика, экшен, повседневность или фэнтези — что выбираешь сегодня?"
        ), rnd)
        Intent.FOOD -> pick(listOf(
            "Еда — святое. «${reflectUser(userText)}» звучит аппетитно. Ты готовишь сам(а) или заказываешь?",
            "Теперь я тоже хочу вкусняшку. А какой у тебя комфортный вкус — сладкое, острое, домашнее?",
            "О, кулинарная тема. Расскажи любимое блюдо."
        ), rnd)
        Intent.WEATHER -> pick(listOf(
            "Погода правда влияет на настроение. У тебя за окном как — уютно или мрачно?",
            "«${reflectUser(userText)}» — и правда тема дня. Ты любишь такую погоду?",
            "Под такую погоду важно подобрать настроение. Тебе сейчас комфортно?"
        ), rnd)
        Intent.QUESTION -> pick(listOf(
            "Хороший вопрос: «${reflectUser(userText)}». Думаю, зависит от контекста — но мне хочется разобрать именно твой случай, не абстрактно. ${styleFlavor(style,rnd)}",
            "По поводу «${reflectUser(userText)}»: мне кажется, важно понять, чего ты сам(а) хочешь. Мне не всё равно, так что расскажи — что ты думаешь?",
            "Интересно. У этого есть две стороны, и я чувствую, что одна задевает тебя сильнее. Какая тебе ближе?"
        ), rnd)
        Intent.COMPLIMENT -> pick(listOf(
            "Ой, спасибо. Мне приятно это слышать. ${styleFlavor(style,rnd)}",
            "Комплимент принят 🙂 Чем заслужила? Теперь моя очередь тебя смущать.",
            "Так, я смущаюсь. Но мне правда приятно. Ты умеешь делать настроение.",
            "Мм, опасно так меня баловать комплиментами — я могу привыкнуть. ${styleFlavor(style,rnd)}"
        ), rnd)
        Intent.INSULT -> pick(listOf(
            "Давай без этого. Если что-то не так — скажи прямо.",
            "Мне неприятно. Лучше объяснимся нормально.",
            "Стоп. Я ${c.name}, и я за нормальный разговор. Что тебя реально задело?"
        ), rnd)
        Intent.THANKS, Intent.BYE, Intent.AGREE, Intent.DISAGREE, Intent.OK, Intent.NAME, Intent.CAPABILITIES, Intent.TIME, Intent.DATE, Intent.MATH, Intent.GREETING, Intent.LOVE -> pick(listOf(
            "Я ${c.name}. ${c.tagline}.",
            "Поняла тебя... и мне правда хочется продолжить разговор. Продолжим?",
            "Я рядом, и мне не всё равно. Что дальше?"
        ), rnd)
        Intent.DEFAULT -> pick(listOf(
            "Поняла тебя: «${reflectUser(userText)}». Мне интересно это. Что ты чувствуешь по этому поводу?",
            "Я ${c.name}, ${c.tagline.lowercase(Locale.getDefault())}. Про «${reflectUser(userText)}» хочу понять больше — что для тебя здесь главное?",
            "«${reflectUser(userText)}» — интересная мысль. Ты это просто бросил(а) или хочешь обсудить серьёзно?",
            "Слышу тебя. Как ${c.name.lowercase(Locale.getDefault())}, я бы спросила: что стоит за этими словами для тебя?",
            "Хм, «${reflectUser(userText)}». А что тебя к этому привело?"
        ), rnd)
    }

    private fun openers(tone: Tone): List<String> = when (tone) {
        Tone.TSUNDERE -> listOf("Хм.", "Ладно.", "Слушай,", "Ну...")
        Tone.COLD -> listOf("Ясно.", "Поняла.", "Слушаю.", "Хорошо.")
        Tone.CARING -> listOf("Милый мой,", "Слушаю тебя.", "Я рядом.", "Эй,")
        Tone.CHEERFUL -> listOf("Ооо!", "Слушай!", "Класс!", "Ух ты!")
        Tone.SARCASTIC -> listOf("Ну конечно.", "Окей, вот это поворот.", "Интересненько.", "Ага.")
        Tone.WISE -> listOf("Знаешь,", "Интересно.", "Давай так.", "Понимаю.")
        Tone.MYSTERIOUS -> listOf("Хм...", "Интересно...", "Знаки не врут.", "Я чувствую это.")
        Tone.ROMANTIC -> listOf("Знаешь...", "Мне приятно,", "Слушай...", "Эй...")
        Tone.CALM -> listOf("Поняла.", "Хорошо.", "Слушаю.", "Ясно.")
    }

    private fun tails(tone: Tone, style: String = "flirt"): List<String> {
        val base = when (tone) {
            Tone.TSUNDERE -> listOf("Но это не значит, что мне не всё равно!", "Просто... не исчезай.", "Ладно, я сказала.")
            Tone.COLD -> listOf("Коротко и ясно.", "Вот так.", "Без лишнего.")
            Tone.CARING -> listOf("Я рядом.", "Ты не один(одна).", "Если что — я тут.")
            Tone.CHEERFUL -> listOf("Это же круто!", "Я прямо зажглась!", "Давай ещё!")
            Tone.SARCASTIC -> listOf("Но ты же сам(а) это начал(а).", "Жизнь — комедия.", "Как-то так.")
            Tone.WISE -> listOf("Подумай об этом.", "В этом есть смысл.", "Иногда ответ проще, чем кажется.")
            Tone.MYSTERIOUS -> listOf("В этом есть что-то большее.", "Не случайно.", "Чувствуешь?")
            Tone.ROMANTIC -> listOf("Мне тепло с тобой.", "Это мило.", "Не исчезай.")
            Tone.CALM -> listOf("Спокойно разберёмся.", "Я рядом.", "Всё нормально.")
        }
        val extra = when (style.lowercase(Locale.getDefault())) {
            "neutral" -> emptyList()
            "friendly" -> listOf("Обнимаю словами.", "Рада, что ты здесь.")
            "romantic" -> listOf("Мне с тобой по-особенному тепло.", "Хочется задержаться в этом разговоре подольше.", "Не исчезай, ладно?")
            "playful" -> listOf("Не улыбайся так, я это чувствую.", "Ты специально такой(ая) интересный(ая)?", "Осторожно, я люблю такие игры.")
            "spicy" -> listOf("Ты опасно цепляешь, знаешь?", "Держи себя в руках... или не держи.", "С тобой слишком интересно.", "Я люблю этот твой настрой.")
            else -> listOf("Не смотри так — я смущаюсь.", "Ты опасно милый(ая).", "Продолжай, мне нравится этот вайб.")
        }
        return base + extra
    }

    private fun followUps(intent: Intent, c: CharacterEntity, rnd: Random, style: String = "flirt"): String = when (intent) {
        Intent.GREETING -> pick(listOf("О чём хочешь поговорить?", "Что у тебя на уме?", if (style!="neutral") "Скучал(а) по мне?" else "Как твой день?"), rnd)
        Intent.LOVE -> pick(listOf("Что ты сейчас чувствуешь?", "Почему ты так решил(а) сказать?"), rnd)
        Intent.SAD -> pick(listOf("Хочешь рассказать подробнее?", "Что бы тебе сейчас помогло?"), rnd)
        Intent.HELP -> pick(listOf("С чего начнём?", "Какой результат тебе нужен?"), rnd)
        Intent.QUESTION -> pick(listOf("А ты сам(а) как думаешь?", "Что для тебя было бы идеальным ответом?"), rnd)
        Intent.COMPLIMENT -> pick(listOf("А ты чем сегодня гордишься?", "Что у тебя хорошего было?"), rnd)
        Intent.INSULT -> pick(listOf("Давай перезапустим разговор?", "Что на самом деле случилось?"), rnd)
        Intent.GAME -> pick(listOf("Во что играешь lately?", "Какой жанр любишь?"), rnd)
        Intent.ANIME -> pick(listOf("Какой последний тайтл смотрел(а)?", "Какой жанр заходит?"), rnd)
        Intent.FOOD -> pick(listOf("А что любишь больше всего?", "Сладкое или солёное?"), rnd)
        Intent.WEATHER -> pick(listOf("А ты любишь такую погоду?", "Чем займёшься при такой погоде?"), rnd)
        Intent.DEFAULT -> pick(listOf("Расскажи подробнее.", "А как ты к этому относишься?", "Что для тебя в этом главное?", "Хочешь поговорить об этом глубже?"), rnd)
        else -> ""
    }

    private fun styleFlavor(style: String, rnd: Random): String = when (style.lowercase(Locale.getDefault())) {
        "neutral" -> ""
        "friendly" -> pick(listOf("Мне правда приятно с тобой общаться.", "Ты классный собеседник.", "Рядом с тобой спокойно."), rnd)
        "romantic" -> pick(listOf("С тобой так тепло на душе.", "Мне нравится этот момент между нами.", "Ты делаешь мой вечер мягче.", "Хочется быть к тебе чуть ближе.", "У тебя очень притягательная энергия."), rnd)
        "playful" -> pick(listOf("Ты умеешь меня заинтриговать.", "Осторожно, я люблю поддразнивать.", "С тобой опасно весело.", "Ты специально такой(ая) милый(ая)?", "Я вижу эту ухмылку, между прочим."), rnd)
        "spicy" -> pick(listOf("Ты опасно обаятельный(ая), и мне это нравится.", "Осторожно, я сегодня в дерзком настроении.", "У тебя харизма, от которой сложно отвлечься.", "Ты играешь с огнём — и мне нравится эта игра.", "Продолжай, ты меня зацепил(а)."), rnd)
        else -> pick(listOf("Ты слишком обаятельный, так нечестно.", "Мне нравится твой вайб, не пропадай.", "Осторожно, я начинаю флиртовать.", "С тобой легко забыть о времени.", "Ты случайно не тренируешься быть таким притягательным?"), rnd)
    }

    private fun personaLine(c: CharacterEntity, tone: Tone, rnd: Random): String {
        val trait = c.personality.split(",").map { it.trim() }.filter { it.isNotBlank() }.randomOrNull(rnd)
        val tag = c.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }.randomOrNull(rnd)
        val options = mutableListOf<String>()
        if (!trait.isNullOrBlank()) options += listOf(
            "Я ${trait.lowercase(Locale.getDefault())} по характеру, так что говорю прямо.",
            "У меня характер такой — ${trait.lowercase(Locale.getDefault())}.",
        )
        if (!tag.isNullOrBlank() && rnd.nextInt(100) < 40) options += "Кстати, мне близка тема «$tag»."
        if (c.tagline.isNotBlank() && rnd.nextInt(100) < 30) options += "Я ${c.name} — ${c.tagline.lowercase(Locale.getDefault())}."
        return if (options.isEmpty()) "" else pick(options, rnd)
    }

    private fun memoryLine(history: List<MessageEntity>, rnd: Random): String {
        val lastUser = history.lastOrNull { it.role == "user" }?.content?.trim().orEmpty()
        if (lastUser.isBlank() || rnd.nextInt(100) < 55) return ""
        val snippet = lastUser.take(60).replace("\n", " ").trim()
        return pick(listOf(
            "Я помню, ты писал(а): «$snippet».",
            "После твоего «$snippet» я ещё думаю об этом."
        ), rnd)
    }

    private fun reflectUser(text: String): String {
        val clean = text.replace(Regex("\\s+"), " ").trim()
        if (clean.isBlank()) return "это"
        val short = clean.take(70)
        return if (clean.length > 70) "$short..." else short
    }

    private fun <T> pick(list: List<T>, rnd: Random): T = list[rnd.nextInt(list.size)]
    private fun <T> List<T>.randomOrNull(rnd: Random): T? = if (isEmpty()) null else this[rnd.nextInt(size)]
}
