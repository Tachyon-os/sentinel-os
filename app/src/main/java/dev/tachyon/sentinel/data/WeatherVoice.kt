package dev.tachyon.sentinel.data

/** How Sentinel talks about the weather: OFF only states it, DRY is wry, SNARKY teases (never mean). */
enum class WxVoice { OFF, DRY, SNARKY }

/** The skies the voice knows; the rest borrow the nearest one. */
fun voiceSky(cond: String) = when (cond) { "CLEAR", "CLOUDY", "RAIN", "STORM", "SNOW", "FOG" -> cond; "DRIZZLE" -> "RAIN"; else -> "CLOUDY" }

private class Lines(val day: List<String>, val night: List<String>)
private fun l(day: List<String>, night: List<String>) = Lines(day, night)

// [sky][voice] in English, then Portuguese, in the same order
private val en = mapOf(
    "CLEAR" to mapOf(
        WxVoice.DRY to l(listOf("Clear skies. Nothing to report, which is suspicious.", "Sun's out. Your screen brightness will lose this fight.", "No clouds detected. Go outside, I'll keep the apps warm."),
            listOf("Clear night. Good seeing for satellites, including me.", "Not a cloud up there. The stars are showing off.")),
        WxVoice.SNARKY to l(listOf("It's gorgeous out and you're looking at a weather app.", "The sun is doing its best. The least you could do is show up.", "Perfect weather. Shame to spend it scrolling. Your call."),
            listOf("Stars are out. Your screen is the brightest thing in the room.", "Clear and calm. Go to bed, the sky will still be there."))),
    "CLOUDY" to mapOf(
        WxVoice.DRY to l(listOf("Grey on grey. The sky is on low power mode.", "Cloudy, mild, unremarkable. Like a Tuesday.", "The sun is buffering."), listOf("Clouds overhead. No stars tonight, only me.")),
        WxVoice.SNARKY to l(listOf("Overcast. Nature's way of saying \"meh\".", "The sky couldn't decide, so it chose beige.", "Clouds all day. Perfect for staying in and blaming the weather."), listOf("Cloudy night. Even the moon called in sick."))),
    "RAIN" to mapOf(
        WxVoice.DRY to l(listOf("Rain today. The umbrella you own is not the umbrella you have.", "Wet out there. Skip the suede.", "Rain about. Roads are slower, so leave earlier."), listOf("Rain through the night. Good sleeping weather.")),
        WxVoice.SNARKY to l(listOf("It's raining. Your hair has been informed.", "Bring an umbrella. Or don't, and make it a whole thing.", "Puddles everywhere. Choose your shoes like your life depends on it."), listOf("Rain on the window. The universe wants you to nap."))),
    "STORM" to mapOf(
        WxVoice.DRY to l(listOf("Thunderstorms. Charge your phone, I'd like to stay on.", "Lightning nearby. Indoors is a strong choice today.", "Storms passing through. Unplug what you love."), listOf("Storms tonight. Expect a dramatic soundtrack.")),
        WxVoice.SNARKY to l(listOf("Thunder. The sky is having a tantrum. Let it.", "Big storm. Great day to finally read that thing you saved.", "Flashes outside. No, that's not the paparazzi."), listOf("Thunder at night. Someone upstairs is moving furniture."))),
    "SNOW" to mapOf(
        WxVoice.DRY to l(listOf("Snow today. Roads as slippery as my patience.", "Freezing out. Layers, then more layers.", "Snowing. Leave ten minutes early, then five more."), listOf("Snow overnight. Expect a white street by morning.")),
        WxVoice.SNARKY to l(listOf("It's snowing. Build something before it turns to slush.", "It's freezing. Your fingers will file a complaint.", "Snow day energy. Tell your boss I said so."), listOf("Snowing in the dark. Very cinematic. Very cold."))),
    "FOG" to mapOf(
        WxVoice.DRY to l(listOf("Fog. Visibility: low. Vibes: cinematic.", "Thick fog about. Headlights on.", "Fog everywhere. The city is buffering."), listOf("Fog tonight. Drive like the road is a rumor.")),
        WxVoice.SNARKY to l(listOf("Can't see the street. Can't see the point of going out either.", "It's so foggy the horror movie is starting without you.", "Fog. Perfect day to be mysterious."), listOf("Foggy night. Great for ghosts, bad for parking."))),
)
private val pt = mapOf(
    "CLEAR" to mapOf(
        WxVoice.DRY to l(listOf("Céu limpo. Nada a relatar, o que é suspeito.", "Sol lá fora. O brilho da tela vai perder essa briga.", "Nenhuma nuvem detectada. Vai lá fora, eu cuido dos apps."),
            listOf("Noite limpa. Ótima para ver satélites, eu incluso.", "Nem uma nuvem. As estrelas estão se exibindo.")),
        WxVoice.SNARKY to l(listOf("Está lindo lá fora e você olhando um app de clima.", "O sol está se esforçando. O mínimo é você aparecer.", "Tempo perfeito. Pena gastar rolando a tela. Você decide."),
            listOf("Estrelas no céu. Sua tela é a coisa mais brilhante do quarto.", "Limpo e calmo. Vai dormir, o céu continua aí amanhã."))),
    "CLOUDY" to mapOf(
        WxVoice.DRY to l(listOf("Cinza sobre cinza. O céu está no modo economia.", "Nublado, ameno, sem graça. Tipo uma terça.", "O sol está carregando."), listOf("Nuvens lá em cima. Sem estrelas hoje, só eu.")),
        WxVoice.SNARKY to l(listOf("Nublado. O jeito da natureza de dizer \"tanto faz\".", "O céu não decidiu e escolheu bege.", "Nuvens o dia todo. Perfeito para ficar em casa e culpar o tempo."), listOf("Noite nublada. Até a lua faltou hoje."))),
    "RAIN" to mapOf(
        WxVoice.DRY to l(listOf("Chuva hoje. O guarda-chuva que você tem não é o que está com você.", "Molhado lá fora. Deixa o tênis branco em casa.", "Chuva por aí. O trânsito anda mais devagar, saia mais cedo."), listOf("Chuva a noite toda. Bom tempo para dormir.")),
        WxVoice.SNARKY to l(listOf("Está chovendo. Seu cabelo já foi avisado.", "Leva guarda-chuva. Ou não, e transforma isso num drama.", "Poças por toda parte. Escolha o sapato como se a vida dependesse disso."), listOf("Chuva na janela. O universo quer que você tire um cochilo."))),
    "STORM" to mapOf(
        WxVoice.DRY to l(listOf("Tempestade. Carrega o celular, eu gostaria de ficar ligado.", "Raios por perto. Ficar em casa é uma ótima escolha.", "Tempestades passando. Tira da tomada o que você ama."), listOf("Tempestade hoje à noite. Trilha sonora dramática garantida.")),
        WxVoice.SNARKY to l(listOf("Trovões. O céu está de birra. Deixa ele.", "Tempestade forte. Dia perfeito para ler aquilo que você salvou.", "Clarões lá fora. Não, não são paparazzi."), listOf("Trovão à noite. Alguém lá em cima está arrastando os móveis."))),
    "SNOW" to mapOf(
        WxVoice.DRY to l(listOf("Neve hoje. As ruas estão tão escorregadias quanto minha paciência.", "Congelante lá fora. Camadas, e depois mais camadas.", "Nevando. Saia dez minutos antes, e mais cinco."), listOf("Neve de madrugada. Rua branca de manhã.")),
        WxVoice.SNARKY to l(listOf("Está nevando. Construa algo antes que vire lama.", "Está congelando. Seus dedos vão fazer uma reclamação.", "Clima de dia de neve. Diz pro seu chefe que eu falei."), listOf("Nevando no escuro. Muito cinematográfico. Muito frio."))),
    "FOG" to mapOf(
        WxVoice.DRY to l(listOf("Neblina. Visibilidade: baixa. Clima: de cinema.", "Neblina densa por aí. Farol aceso.", "Neblina para todo lado. A cidade está carregando."), listOf("Neblina hoje à noite. Dirija como se a estrada fosse um boato.")),
        WxVoice.SNARKY to l(listOf("Não dá para ver a rua. Nem o motivo para sair.", "Tanta neblina que o filme de terror começou sem você.", "Neblina. Dia perfeito para ser misterioso."), listOf("Noite com neblina. Ótima para fantasmas, péssima para estacionar."))),
)

private fun sky(cond: String, p: Boolean) = when (voiceSky(cond)) {
    "CLEAR" -> if (p) "Céu limpo" else "Clear"; "CLOUDY" -> if (p) "Nublado" else "Cloudy"; "RAIN" -> if (p) "Chuva" else "Rain"
    "STORM" -> if (p) "Tempestades" else "Thunderstorms"; "SNOW" -> if (p) "Neve" else "Snow"; else -> if (p) "Neblina" else "Fog"
}

/** OFF's line: the day in plain words. */
fun plainLine(w: Weather, p: Boolean) = if (p) "${sky(w.cond, true)} hoje. Máxima ${w.hi}°, mínima ${w.lo}°" + (if (w.rain >= 30) ", ${w.rain}% de chance de chuva." else ", sem chuva prevista.")
    else "${sky(w.cond, false)} today. High ${w.hi}°, low ${w.lo}°" + (if (w.rain >= 30) ", ${w.rain}% chance of rain." else ", no rain expected.")

/** Sentinel's lines for this sky, in its voice; the night ones after dark when there are any. */
fun voiceLines(w: Weather, voice: WxVoice, night: Boolean, p: Boolean): List<String> {
    if (voice == WxVoice.OFF) return listOf(plainLine(w, p))
    val lines = (if (p) pt else en).getValue(voiceSky(w.cond)).getValue(voice)
    return if (night && lines.night.isNotEmpty()) lines.night else lines.day
}

/** MOOD's word for the sky. */
fun skyWord(cond: String, night: Boolean, p: Boolean) = when (voiceSky(cond)) {
    "CLEAR" -> if (night) (if (p) "NOITE LIMPA." else "CLEAR NIGHT.") else if (p) "ENSOLARADO." else "SUNNY."
    "CLOUDY" -> if (p) "CINZA." else "GREY."; "RAIN" -> if (p) "MOLHADO." else "WET."; "STORM" -> if (p) "BARULHO." else "LOUD."
    "SNOW" -> if (p) "GELADO." else "FREEZING."; else -> if (p) "NEBLINA." else "HAZY."
}

/** CHAT's questions, in the order they're offered. */
enum class WxAsk { TOMORROW, STOPS, WEAR, WIND }

/** CHAT's answers, from the forecast itself; [hour] is now, [speed] the wind unit. */
fun answer(ask: WxAsk, w: Weather, hour: Int, speed: String, voice: WxVoice, p: Boolean): String {
    val snark = voice == WxVoice.SNARKY; val dry = voice == WxVoice.DRY
    fun tail(s: String, d: String) = if (snark) " $s" else if (dry) " $d" else ""
    return when (ask) {
        WxAsk.TOMORROW -> w.days.getOrNull(1)?.let { d ->
            if (p) "Amanhã: ${d.lo}° a ${d.hi}°, ${d.rain}% de chance de chuva." + tail(if (d.hi > w.hi) "Um pouco mais quente. De nada." else "Nada de muito emocionante.", "Parecido com hoje.")
            else "Tomorrow: ${d.lo}° to ${d.hi}°, ${d.rain}% chance of rain." + tail(if (d.hi > w.hi) "A bit warmer. You're welcome." else "Nothing too exciting.", "Much like today.")
        } ?: if (p) "Ainda não tenho a previsão de amanhã." else "I don't have tomorrow's forecast yet."
        WxAsk.STOPS -> {
            val wet = w.hourRain.drop(hour).indexOfFirst { it >= 30 }
            if (wet < 0) (if (p) "Não há chuva para parar." else "There's nothing to stop.") + tail(if (p) "Relaxa." else "Relax.", if (p) "Fica seco." else "It stays dry.")
            else {
                val dryAt = w.hourRain.drop(hour + wet).indexOfFirst { it < 30 }.let { if (it < 0) null else hour + wet + it }
                if (dryAt == null) (if (p) "Não para hoje." else "Not today, it doesn't.") + tail(if (p) "Aceita o destino." else "Accept your fate.", if (p) "Amanhã, talvez." else "Maybe tomorrow.")
                else (if (p) "Por volta das %02d:00 cai abaixo de 30%%." else "Around %02d:00 it drops below 30%%.").format(dryAt) + tail(if (p) "Planeje sua saída heroica." else "Plan your heroic exit then.", if (p) "O jantar pode ser seco." else "Dinner can be dry.")
            }
        }
        WxAsk.WEAR -> when {
            w.temp < 5 -> (if (p) "Casaco, luvas, gorro." else "Coat, gloves, hat.") + tail(if (p) "Todos eles." else "All of them.", if (p) "Sério." else "Seriously.")
            w.rain >= 50 -> (if (p) "Jaqueta de chuva e um sapato que você não ama." else "Rain jacket and shoes you don't love.") + tail(if (p) "Não o branco." else "Not the white ones.", "")
            w.temp > 25 -> (if (p) "Roupa leve e protetor solar, UV ${w.uvMax ?: w.uv ?: 0}." else "Light clothes and sunscreen, UV ${w.uvMax ?: w.uv ?: 0}.") + tail(if (p) "Sim, hoje." else "Yes, today.", "")
            else -> (if (p) "Uma jaqueta leve resolve." else "A light jacket will do.") + tail("", if (p) "Provavelmente." else "Probably.")
        }.trim()
        WxAsk.WIND -> {
            val from = w.windFrom?.let { " " + (if (p) "do " else "from the ") + compass(it) } ?: ""
            "${w.wind} ${speed.lowercase()}$from." + if (w.wind > 30) (if (p) " Segura o chapéu." else " Hold on to your hat.") else tail(if (p) "Seu cabelo está seguro." else "Your hair is safe.", if (p) "Bem calmo." else "Calm enough.")
        }
    }
}

/** A CHAT question as you'd type it, and as its quick-reply chip. */
fun question(ask: WxAsk, p: Boolean) = when (ask) {
    WxAsk.TOMORROW -> if (p) "E amanhã?" else "Tomorrow?"
    WxAsk.STOPS -> if (p) "Quando para de chover?" else "When does it stop?"
    WxAsk.WEAR -> if (p) "O que eu visto?" else "What to wear?"
    WxAsk.WIND -> if (p) "Está ventando?" else "Is it windy?"
}

/** What a STACK tile can show, in the order a tap cycles through them. */
val WxTiles = listOf("RAIN", "WIND", "FEELS", "UV", "HUMIDITY", "AIR", "SUNSET", "RANGE")

/** The next thing a STACK tile shows: the first one not already on another tile. */
fun nextTile(tiles: List<String>, at: Int): List<String> {
    val now = tiles.getOrNull(at) ?: return tiles
    val free = (WxTiles.drop(WxTiles.indexOf(now) + 1) + WxTiles).firstOrNull { it !in tiles } ?: return tiles
    return tiles.toMutableList().also { it[at] = free }
}
