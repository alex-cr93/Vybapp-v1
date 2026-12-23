package com.example.ui.components

import java.text.Normalizer
import java.util.Locale

internal data class EmojiCategorySection(
    val id: String,
    val titleEs: String,
    val iconEmoji: String,
    val emojis: List<String>
)

internal data class SearchableEmoji(
    val emoji: String,
    val keywords: String
) {
    internal val normalizedKeywords: String = normalizeEmojiSearchQuery(keywords)
    internal val keywordTokens: List<String> = normalizedKeywords.split(' ').filter { it.isNotEmpty() }
}

private val DIACRITICS_REGEX = Regex("\\p{Mn}+")

internal fun normalizeEmojiSearchQuery(raw: String): String {
    if (raw.isBlank()) return ""
    val decomposed = Normalizer.normalize(raw.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
    return DIACRITICS_REGEX.replace(decomposed, "")
        .replace(Regex("\\s+"), " ")
        .trim()
}

/**
 * Fast, deterministic bilingual (Spanish + English) on-device emoji search catalog
 * with accent-insensitive matching, multi-word queries, and Unicode name fallback.
 */
internal object EmojiSearchCatalog {

    val entries: List<SearchableEmoji> = listOf(
        // Smileys & laughter
        SearchableEmoji("😀", "cara feliz sonrisa alegre grin happy smile"),
        SearchableEmoji("😃", "cara feliz sonrisa ojos grandes smile happy"),
        SearchableEmoji("😄", "cara riendo sonrisa alegre laugh happy smile"),
        SearchableEmoji("😁", "sonrisa dientes feliz grin beam smile"),
        SearchableEmoji("😆", "risa jaja xd carcajada laugh haha"),
        SearchableEmoji("😅", "risa nerviosa sudor alivio sweat smile nervous"),
        SearchableEmoji("🤣", "risa carcajada llorando jaja lol rofl lmao"),
        SearchableEmoji("😂", "risa llorando de risa jaja lol joy tears laugh"),
        SearchableEmoji("🙂", "sonrisa leve bien normal slight smile ok"),
        SearchableEmoji("🙃", "al reves ironico sarcasmo upside down silly"),
        SearchableEmoji("🫠", "derritiendo calor verguenza melting melt"),
        SearchableEmoji("😉", "guino complicidad coqueto wink flirt"),
        SearchableEmoji("😊", "sonrojado feliz tierno blush happy warm"),
        SearchableEmoji("😇", "angel inocente santo bueno halo innocent"),
        SearchableEmoji("🥰", "enamorado corazones amor carino love hearts adore"),
        SearchableEmoji("😍", "ojos corazon enamorado me encanta love heart eyes"),
        SearchableEmoji("🤩", "estrellas emocionado fan asombro star struck wow"),
        SearchableEmoji("😘", "beso corazon te amo kiss love muak"),
        SearchableEmoji("😗", "beso silbar kiss"),
        SearchableEmoji("😚", "beso sonrojado carino kiss blush"),
        SearchableEmoji("😙", "beso sonrisa kiss smile"),
        SearchableEmoji("🥲", "sonrisa lagrima emocionado proud tear smile"),
        SearchableEmoji("😋", "rico delicioso comida lengua yum delicious tasty"),
        SearchableEmoji("😛", "lengua broma chiste tongue playful"),
        SearchableEmoji("😜", "guino lengua loco divertido wink tongue crazy"),
        SearchableEmoji("🤪", "loco chistoso zany crazy goofy"),
        SearchableEmoji("😝", "lengua broma risa squinting tongue"),
        SearchableEmoji("🤑", "dinero plata rico dolares money rich cash"),
        SearchableEmoji("🤗", "abrazo carino tierno hug warm"),
        SearchableEmoji("🤭", "ups risa tapando boca oops giggle shy"),
        SearchableEmoji("🫢", "sorpresa tapando boca gasp shock"),
        SearchableEmoji("🫣", "espiando pena timido peeking shy"),
        SearchableEmoji("🤫", "silencio secreto callar shh quiet secret"),
        SearchableEmoji("🤔", "pensando duda hmm thinking wonder"),
        SearchableEmoji("🫡", "saludo militar respeto si senor salute respect"),
        SearchableEmoji("🤐", "boca cerrada secreto callado zipper quiet"),
        SearchableEmoji("🤨", "ceja levantada sospecha duda raised eyebrow sus"),
        SearchableEmoji("😐", "serio neutral sin expresion neutral meh"),
        SearchableEmoji("😑", "fastidiado sin expresion expressionless"),
        SearchableEmoji("😶", "sin palabras callado mudo speechless"),
        SearchableEmoji("😏", "picaro coqueto smirk sly"),
        SearchableEmoji("😒", "aburrido molesto celoso unamused annoyed"),
        SearchableEmoji("🙄", "ojos en blanco que pereza eye roll whatever"),
        SearchableEmoji("😬", "mueca incomodo nervioso grimace awkward"),
        SearchableEmoji("😮‍💨", "suspiro alivio cansado exhale sigh relief"),
        SearchableEmoji("🤥", "mentira pinocho nariz liar lie"),
        SearchableEmoji("😌", "aliviado paz tranquilo relieved peaceful"),
        SearchableEmoji("😔", "triste pensativo bajon sad pensive"),
        SearchableEmoji("😪", "sueno cansado dormir sleepy tired"),
        SearchableEmoji("🤤", "babeando antojo rico drool craving"),
        SearchableEmoji("😴", "durmiendo zzz sueno buenas noches sleep night"),
        SearchableEmoji("😷", "mascarilla enfermo doctor mask sick"),
        SearchableEmoji("🤒", "fiebre enfermo termometro fever sick"),
        SearchableEmoji("🤕", "herido golpe dolor cabeza hurt bandage"),
        SearchableEmoji("🤢", "asco nausea enfermo sick gross"),
        SearchableEmoji("🤮", "vomito asco vomit gross"),
        SearchableEmoji("🤧", "estornudo gripe resfriado sneeze cold"),
        SearchableEmoji("🥵", "calor sofocado fuego hot sweat heat"),
        SearchableEmoji("🥶", "frio congelado hielo cold freezing"),
        SearchableEmoji("🥴", "mareado borracho woozy dizzy"),
        SearchableEmoji("😵", "mareado aturdido dizzy knockout"),
        SearchableEmoji("🤯", "mente explotada wow increible mind blown"),
        SearchableEmoji("🤠", "vaquero sombrero cowboy yeehaw"),
        SearchableEmoji("🥳", "fiesta cumpleanos celebracion party birthday"),
        SearchableEmoji("🥸", "disfraz lentes bigote disguise incognito"),
        SearchableEmoji("😎", "lentes cool genial gafas sunglasses cool"),
        SearchableEmoji("🤓", "nerd inteligente estudiar lentes nerd geek"),
        SearchableEmoji("🧐", "monoculo investigar curioso monocle inspect"),
        SearchableEmoji("😕", "confundido duda confused"),
        SearchableEmoji("🫤", "incomodo duda meh diagonal mouth"),
        SearchableEmoji("😟", "preocupado nervioso worried"),
        SearchableEmoji("🙁", "triste leve ligeramente triste slight frown"),
        SearchableEmoji("☹️", "triste ceño fruncido sad frown"),
        SearchableEmoji("😮", "sorpresa boca abierta wow surprised"),
        SearchableEmoji("😯", "asombro sorprendido hushed surprised"),
        SearchableEmoji("😲", "impresionado shock astonished shocked"),
        SearchableEmoji("😳", "sonrojado pena verguenza flushed embarrassed"),
        SearchableEmoji("🥺", "por favor ojitos tierno triste pleading puppy"),
        SearchableEmoji("🥹", "lagrimas emocion conmovido holding back tears"),
        SearchableEmoji("😦", "asustado preocupado frowning open"),
        SearchableEmoji("😧", "angustiado preocupado anguished"),
        SearchableEmoji("😨", "miedo susto asustado fearful scared"),
        SearchableEmoji("😰", "ansiedad sudor miedo anxious nervous"),
        SearchableEmoji("😥", "triste alivio lagrima sad relieved"),
        SearchableEmoji("😢", "llorando triste lagrima cry sad tear"),
        SearchableEmoji("😭", "llorando mucho desconsolado sob cry loud"),
        SearchableEmoji("😱", "grito terror susto omg scream shock fear"),
        SearchableEmoji("😖", "frustrado molesto confounded"),
        SearchableEmoji("😣", "esfuerzo aguantando persevere"),
        SearchableEmoji("😞", "decepcionado triste disappointed"),
        SearchableEmoji("😓", "sudor estres cansado downcast sweat"),
        SearchableEmoji("😩", "cansado agotado queja weary exhausted"),
        SearchableEmoji("😫", "exhausto cansado harto tired"),
        SearchableEmoji("🥱", "bostezo sueno aburrido yawn sleepy"),
        SearchableEmoji("😤", "enojado humo orgullo triumph angry"),
        SearchableEmoji("😡", "enojado furioso bravo rabia angry mad rage"),
        SearchableEmoji("😠", "molesto enojado bravo angry mad"),
        SearchableEmoji("🤬", "groseria furioso maldicion cursing swearing"),
        SearchableEmoji("😈", "diablito travieso malvado devil mischievous"),
        SearchableEmoji("👿", "diablo enojado angry devil"),
        SearchableEmoji("💀", "calavera muerto risa skull dead"),
        SearchableEmoji("☠️", "calavera peligro pirata skull crossbones"),
        SearchableEmoji("💩", "caca popo broma poop poo"),
        SearchableEmoji("🤡", "payaso broma clown"),
        SearchableEmoji("👻", "fantasma halloween susto ghost boo"),
        SearchableEmoji("👽", "alien extraterrestre ovni alien ufo"),
        SearchableEmoji("👾", "videojuego monstruo retro alien game"),
        SearchableEmoji("🤖", "robot inteligencia artificial bot robot ai"),
        SearchableEmoji("😺", "gato feliz sonrisa cat smile"),
        SearchableEmoji("😸", "gato riendo cat grin"),
        SearchableEmoji("😹", "gato llorando risa cat joy"),
        SearchableEmoji("😻", "gato enamorado corazon cat love"),
        SearchableEmoji("🙈", "mono no ver pena verguenza see no evil monkey"),
        SearchableEmoji("🙉", "mono no oir hear no evil monkey"),
        SearchableEmoji("🙊", "mono no hablar ups speak no evil monkey"),

        // Hearts & Love
        SearchableEmoji("❤️", "corazon rojo amor te amo love heart red"),
        SearchableEmoji("🩷", "corazon rosado rosa amor pink heart"),
        SearchableEmoji("🧡", "corazon naranja amor orange heart"),
        SearchableEmoji("💛", "corazon amarillo amistad amor yellow heart"),
        SearchableEmoji("💚", "corazon verde naturaleza amor green heart"),
        SearchableEmoji("🩵", "corazon celeste azul claro light blue heart"),
        SearchableEmoji("💙", "corazon azul amor confianza blue heart"),
        SearchableEmoji("💜", "corazon morado violeta purpura purple heart"),
        SearchableEmoji("🖤", "corazon negro oscuro black heart"),
        SearchableEmoji("🩶", "corazon gris grey gray heart"),
        SearchableEmoji("🤍", "corazon blanco puro paz white heart"),
        SearchableEmoji("🤎", "corazon cafe marron brown heart"),
        SearchableEmoji("💔", "corazon roto desamor triste broken heart"),
        SearchableEmoji("❤️‍🔥", "corazon fuego pasion amor heart on fire"),
        SearchableEmoji("❤️‍🩹", "corazon sanando curando mending heart"),
        SearchableEmoji("💕", "dos corazones amor carino two hearts love"),
        SearchableEmoji("💞", "corazones girando amor revolving hearts"),
        SearchableEmoji("💓", "corazon latiendo emocion beating heart"),
        SearchableEmoji("💗", "corazon creciendo amor growing heart"),
        SearchableEmoji("💖", "corazon brillante chispas sparkling heart"),
        SearchableEmoji("💘", "corazon flecha cupido amor cupid arrow heart"),
        SearchableEmoji("💝", "corazon regalo lazo amor gift heart"),
        SearchableEmoji("💋", "beso labios marca kiss lips"),
        SearchableEmoji("💌", "carta amor mensaje correo love letter"),
        SearchableEmoji("💯", "cien perfecto total 100 hundred perfect"),
        SearchableEmoji("💢", "enojo furia simbolo anger"),
        SearchableEmoji("💥", "explosion boom choque bomba boom collision"),
        SearchableEmoji("💫", "estrella mareo brillo dizzy star"),
        SearchableEmoji("💦", "gotas agua sudor sweat drops splash"),
        SearchableEmoji("💨", "viento rapido correr humo dash wind"),
        SearchableEmoji("💬", "burbuja mensaje chat hablar speech bubble"),
        SearchableEmoji("💭", "pensamiento nube pensar thought balloon"),
        SearchableEmoji("💤", "dormir sueno zzz sleep"),

        // Hands & Gestures
        SearchableEmoji("👋", "hola adios mano saludo wave hello hi bye"),
        SearchableEmoji("🤚", "mano parada alto raised back hand"),
        SearchableEmoji("🖐️", "mano abierta cinco dedos hand splayed"),
        SearchableEmoji("✋", "mano alto esperar parar stop hand"),
        SearchableEmoji("👌", "ok perfecto bien mano ok perfect"),
        SearchableEmoji("🤌", "gesto italiano que dices pinched fingers"),
        SearchableEmoji("🤏", "poquito pequeno poco pinching hand little"),
        SearchableEmoji("✌️", "paz victoria dos dedos peace victory"),
        SearchableEmoji("🤞", "dedos cruzados suerte crossed fingers luck"),
        SearchableEmoji("🫰", "chasquido corazon coreano dinero hand snap"),
        SearchableEmoji("🤟", "te quiero amor rock love you gesture"),
        SearchableEmoji("🤘", "rock metal fiesta cuernos rock on"),
        SearchableEmoji("🤙", "pura vida llamar shaka surf call me shaka"),
        SearchableEmoji("👈", "izquierda senalar dedo point left"),
        SearchableEmoji("👉", "derecha senalar dedo point right"),
        SearchableEmoji("👆", "arriba senalar dedo point up"),
        SearchableEmoji("👇", "abajo senalar dedo point down"),
        SearchableEmoji("☝️", "uno idea arriba dedo index up"),
        SearchableEmoji("👍", "pulgar arriba bien ok like me gusta thumbs up"),
        SearchableEmoji("👎", "pulgar abajo mal no me gusta dislike thumbs down"),
        SearchableEmoji("✊", "puno fuerza lucha fist power"),
        SearchableEmoji("👊", "puno choque saludo fist bump punch"),
        SearchableEmoji("🤛", "puno izquierda left fist"),
        SearchableEmoji("🤜", "puno derecha right fist"),
        SearchableEmoji("👏", "aplausos bravo felicidades clap applause"),
        SearchableEmoji("🙌", "manos arriba celebrar gracias yay raising hands"),
        SearchableEmoji("🫶", "manos corazon amor heart hands love"),
        SearchableEmoji("👐", "manos abiertas abrazo open hands"),
        SearchableEmoji("🤲", "palmas juntas pedir palms up"),
        SearchableEmoji("🤝", "apreton manos trato acuerdo handshake deal"),
        SearchableEmoji("🙏", "gracias por favor orar rezar amen pray please thanks"),
        SearchableEmoji("✍️", "escribir mano lapiz writing"),
        SearchableEmoji("💅", "unas diva elegante nail polish"),
        SearchableEmoji("💪", "fuerza musculo gym fuerte muscle strong flex"),
        SearchableEmoji("👀", "ojos mirando atento chisme eyes look watch"),
        SearchableEmoji("👁️", "ojo mirar eye"),
        SearchableEmoji("🧠", "cerebro mente pensar inteligente brain smart"),
        SearchableEmoji("🗣️", "hablando gritar voz speaking"),

        // People & Expressions
        SearchableEmoji("👶", "bebe nino baby"),
        SearchableEmoji("👧", "nina chica girl"),
        SearchableEmoji("👦", "nino chico boy"),
        SearchableEmoji("👩", "mujer chica woman"),
        SearchableEmoji("👨", "hombre chico man"),
        SearchableEmoji("👵", "abuela mayor grandma"),
        SearchableEmoji("👴", "abuelo mayor grandpa"),
        SearchableEmoji("🤷", "no se encoger hombros shrug dunno"),
        SearchableEmoji("🤷‍♀️", "no se mujer encoger hombros woman shrug"),
        SearchableEmoji("🤷‍♂️", "no se hombre encoger hombros man shrug"),
        SearchableEmoji("🤦", "que pena error cara mano facepalm"),
        SearchableEmoji("🤦‍♀️", "mujer cara mano error woman facepalm"),
        SearchableEmoji("🤦‍♂️", "hombre cara mano error man facepalm"),
        SearchableEmoji("🙆", "ok bien gesto ok person"),
        SearchableEmoji("🙅", "no nunca prohibido no gesture"),
        SearchableEmoji("🙋", "yo levantar mano saludo raising hand"),
        SearchableEmoji("💃", "bailar mujer fiesta salsa dancer woman"),
        SearchableEmoji("🕺", "bailar hombre fiesta disco dancer man"),
        SearchableEmoji("🏃", "correr deporte ejercicio run running"),
        SearchableEmoji("🧘", "yoga meditar paz calma meditate"),
        SearchableEmoji("👨‍💻", "programador trabajo computadora developer tech"),
        SearchableEmoji("👩‍💻", "programadora trabajo computadora developer tech"),
        SearchableEmoji("👨‍👩‍👧‍👦", "familia padres hijos family"),
        SearchableEmoji("👩‍❤️‍👨", "pareja amor novios couple love"),
        SearchableEmoji("🫂", "abrazo consuelo amistad people hugging"),
        SearchableEmoji("👑", "corona rey reina jefe crown king queen"),

        // Animals & Nature
        SearchableEmoji("🐶", "perro cachorro mascota guau dog puppy"),
        SearchableEmoji("🐱", "gato gatito mascota miau cat kitty"),
        SearchableEmoji("🐭", "raton mouse"),
        SearchableEmoji("🐹", "hamster mascota hamster"),
        SearchableEmoji("🐰", "conejo conejito bunny rabbit"),
        SearchableEmoji("🦊", "zorro fox"),
        SearchableEmoji("🐻", "oso osito bear"),
        SearchableEmoji("🐼", "panda oso panda"),
        SearchableEmoji("🐨", "koala"),
        SearchableEmoji("🐯", "tigre tiger"),
        SearchableEmoji("🦁", "leon rey lion"),
        SearchableEmoji("🐮", "vaca cow"),
        SearchableEmoji("🐷", "cerdo chancho pig"),
        SearchableEmoji("🐸", "rana sapo frog"),
        SearchableEmoji("🐵", "mono chango monkey"),
        SearchableEmoji("🐔", "pollo gallina chicken"),
        SearchableEmoji("🐧", "pinguino penguin"),
        SearchableEmoji("🐦", "pajaro ave bird"),
        SearchableEmoji("🦅", "aguila eagle"),
        SearchableEmoji("🦆", "pato duck"),
        SearchableEmoji("🦉", "buho lechuza owl"),
        SearchableEmoji("🐺", "lobo wolf"),
        SearchableEmoji("🐴", "caballo horse"),
        SearchableEmoji("🦄", "unicornio magico unicorn"),
        SearchableEmoji("🐝", "abeja miel bee"),
        SearchableEmoji("🦋", "mariposa butterfly"),
        SearchableEmoji("🐢", "tortuga lento turtle"),
        SearchableEmoji("🐍", "serpiente culebra snake"),
        SearchableEmoji("🦖", "dinosaurio trex dinosaur"),
        SearchableEmoji("🐙", "pulpo octopus"),
        SearchableEmoji("🐬", "delfin mar dolphin"),
        SearchableEmoji("🐳", "ballena mar whale"),
        SearchableEmoji("🦈", "tiburon shark"),
        SearchableEmoji("🦥", "perezoso costa rica sloth"),
        SearchableEmoji("🌸", "flor cerezo primavera rosa cherry blossom flower"),
        SearchableEmoji("🌹", "rosa flor amor romantica rose flower"),
        SearchableEmoji("🌻", "girasol flor sol sunflower"),
        SearchableEmoji("🌺", "flor hibisco tropical hibiscus"),
        SearchableEmoji("🌷", "tulipan flor tulip"),
        SearchableEmoji("💐", "ramo flores regalo bouquet flowers"),
        SearchableEmoji("🌴", "palmera playa tropical palm tree"),
        SearchableEmoji("🌳", "arbol bosque naturaleza tree"),
        SearchableEmoji("🌵", "cactus desierto cactus"),
        SearchableEmoji("🍀", "trebol suerte cuatro hojas clover luck"),
        SearchableEmoji("🍁", "hoja otono maple leaf"),
        SearchableEmoji("🌍", "mundo tierra planeta earth world"),
        SearchableEmoji("🌎", "america mundo tierra planeta earth world"),
        SearchableEmoji("🌙", "luna noche buenas noches moon night"),
        SearchableEmoji("☀️", "sol dia verano calor sun sunny"),
        SearchableEmoji("⭐", "estrella favorito brillar star"),
        SearchableEmoji("🌟", "estrella brillante glow star"),
        SearchableEmoji("✨", "brillos magia chispas limpio sparkles magic"),
        SearchableEmoji("⚡", "rayo energia rapido electricidad lightning bolt zap"),
        SearchableEmoji("🔥", "fuego caliente genial top lit fire flame hot"),
        SearchableEmoji("🌈", "arcoiris colores lluvia rainbow"),
        SearchableEmoji("☁️", "nube clima cloud"),
        SearchableEmoji("🌧️", "lluvia nube clima rain"),
        SearchableEmoji("⛈️", "tormenta rayo lluvia storm"),
        SearchableEmoji("❄️", "nieve frio invierno snow winter"),
        SearchableEmoji("🌊", "ola mar playa agua wave ocean sea"),

        // Food & Drink
        SearchableEmoji("🍎", "manzana fruta roja apple fruit"),
        SearchableEmoji("🍌", "banano platano fruta banana"),
        SearchableEmoji("🍉", "sandia fruta verano watermelon"),
        SearchableEmoji("🍇", "uvas fruta grapes"),
        SearchableEmoji("🍓", "fresa frutilla fruta strawberry"),
        SearchableEmoji("🍒", "cerezas fruta cherries"),
        SearchableEmoji("🍑", "durazno melocoton peach"),
        SearchableEmoji("🥭", "mango fruta tropical mango"),
        SearchableEmoji("🍍", "pina fruta tropical pineapple"),
        SearchableEmoji("🥥", "coco tropical coconut"),
        SearchableEmoji("🥑", "aguacate palta avocado"),
        SearchableEmoji("🌶️", "chile picante fuego pepper spicy"),
        SearchableEmoji("🍔", "hamburguesa comida rapida burger hamburger"),
        SearchableEmoji("🍟", "papas fritas comida fries"),
        SearchableEmoji("🍕", "pizza comida italiana pizza"),
        SearchableEmoji("🌭", "perro caliente hotdog"),
        SearchableEmoji("🌮", "taco comida mexicana taco"),
        SearchableEmoji("🌯", "burrito comida burrito"),
        SearchableEmoji("🥪", "sandwich emparedado sandwich"),
        SearchableEmoji("🍝", "pasta espagueti spaghetti"),
        SearchableEmoji("🍣", "sushi comida japonesa sushi"),
        SearchableEmoji("🍗", "pollo frito comida chicken"),
        SearchableEmoji("🥩", "carne asada bistec steak meat"),
        SearchableEmoji("🍳", "huevo desayuno cocinar egg breakfast"),
        SearchableEmoji("🥞", "panqueques desayuno pancakes"),
        SearchableEmoji("🥐", "croissant pan desayuno"),
        SearchableEmoji("🍿", "palomitas cine pelicula popcorn movie"),
        SearchableEmoji("🍩", "dona rosquilla dulce donut"),
        SearchableEmoji("🍪", "galleta dulce cookie"),
        SearchableEmoji("🎂", "pastel queque cumpleanos torta birthday cake"),
        SearchableEmoji("🍰", "pastel postre rebanada cake dessert"),
        SearchableEmoji("🍫", "chocolate dulce barra chocolate"),
        SearchableEmoji("🍬", "dulce caramelo candy"),
        SearchableEmoji("🍦", "helado cono postre ice cream"),
        SearchableEmoji("☕", "cafe cafecito manana caliente coffee espresso"),
        SearchableEmoji("🍵", "te verde bebida tea"),
        SearchableEmoji("🧋", "te burbujas boba bubble tea"),
        SearchableEmoji("🧃", "jugo bebida juice"),
        SearchableEmoji("🍺", "cerveza birra bebida fiesta beer"),
        SearchableEmoji("🍻", "cervezas brindis salud cheers beer"),
        SearchableEmoji("🥂", "brindis copas champan celebracion cheers champagne"),
        SearchableEmoji("🍷", "vino copa bebida wine"),
        SearchableEmoji("🍹", "coctel playa bebida tropical cocktail"),
        SearchableEmoji("🥃", "whisky trago vaso whiskey"),
        SearchableEmoji("🥤", "refresco vaso bebida soda cup"),

        // Activities, Sports & Celebrations
        SearchableEmoji("⚽", "futbol balon pelota deporte soccer football"),
        SearchableEmoji("🏀", "baloncesto basquet deporte basketball"),
        SearchableEmoji("🏈", "futbol americano deporte football"),
        SearchableEmoji("⚾", "beisbol deporte baseball"),
        SearchableEmoji("🎾", "tenis deporte tennis"),
        SearchableEmoji("🏐", "voleibol deporte volleyball"),
        SearchableEmoji("🥊", "boxeo guante pelea boxing"),
        SearchableEmoji("🏋️", "pesas gimnasio entrenar gym workout"),
        SearchableEmoji("🚴", "bicicleta ciclismo bike cycling"),
        SearchableEmoji("🏊", "nadar piscina deporte swim"),
        SearchableEmoji("🏄", "surf playa ola surf"),
        SearchableEmoji("🏆", "trofeo copa ganador campeon trophy winner"),
        SearchableEmoji("🥇", "medalla oro primero ganador gold medal"),
        SearchableEmoji("🎮", "videojuegos control jugar gamer gaming controller"),
        SearchableEmoji("🎯", "diana objetivo meta target bullseye"),
        SearchableEmoji("🎲", "dado juego suerte dice"),
        SearchableEmoji("🎸", "guitarra musica rock guitar music"),
        SearchableEmoji("🎵", "musica nota cancion music note"),
        SearchableEmoji("🎶", "musica notas cancion music notes"),
        SearchableEmoji("🎧", "audifonos auriculares musica escuchar headphones"),
        SearchableEmoji("🎤", "microfono cantar karaoke audio mic"),
        SearchableEmoji("🎬", "cine pelicula claqueta movie film"),
        SearchableEmoji("🎨", "arte pintura dibujar art paint"),
        SearchableEmoji("🎉", "fiesta confeti celebracion felicidades party celebration tada"),
        SearchableEmoji("🎊", "confeti fiesta celebracion confetti"),
        SearchableEmoji("🎈", "globo fiesta cumpleanos balloon party"),
        SearchableEmoji("🎁", "regalo sorpresa cumpleanos gift present"),
        SearchableEmoji("🎆", "fuegos artificiales celebracion fireworks"),
        SearchableEmoji("🎄", "navidad arbol fiesta christmas"),
        SearchableEmoji("🎃", "halloween calabaza pumpkin"),

        // Travel, Places & Transport
        SearchableEmoji("🚗", "carro auto coche manejar car drive"),
        SearchableEmoji("🚕", "taxi uber carro taxi"),
        SearchableEmoji("🚌", "bus autobus transporte bus"),
        SearchableEmoji("🏍️", "moto motocicleta motorcycle"),
        SearchableEmoji("🚲", "bicicleta bici bicycle"),
        SearchableEmoji("✈️", "avion viaje volar vacaciones airplane flight travel"),
        SearchableEmoji("🚀", "cohete rapido despegar espacio rocket launch"),
        SearchableEmoji("🚢", "barco crucero mar ship"),
        SearchableEmoji("🏠", "casa hogar vivienda house home"),
        SearchableEmoji("🏢", "edificio oficina trabajo office building"),
        SearchableEmoji("🏥", "hospital medico salud hospital"),
        SearchableEmoji("🏖️", "playa vacaciones sol arena beach vacation"),
        SearchableEmoji("🏔️", "montana nieve naturaleza mountain"),
        SearchableEmoji("🌋", "volcan lava naturaleza volcano"),
        SearchableEmoji("🏕️", "acampar campamento camping"),
        SearchableEmoji("🗺️", "mapa viaje ubicacion map"),
        SearchableEmoji("📍", "ubicacion pin lugar direccion location pin"),

        // Objects, Tech, Money & Time
        SearchableEmoji("📱", "celular telefono movil smartphone phone"),
        SearchableEmoji("💻", "computadora laptop trabajo pc computer"),
        SearchableEmoji("⌨️", "teclado escribir keyboard"),
        SearchableEmoji("📷", "camara foto fotografia camera photo"),
        SearchableEmoji("📸", "camara flash foto selfie camera"),
        SearchableEmoji("🎥", "video camara grabar movie camera"),
        SearchableEmoji("📞", "telefono llamada llamar phone call"),
        SearchableEmoji("🔋", "bateria energia carga battery"),
        SearchableEmoji("💡", "idea bombillo luz foco idea bulb"),
        SearchableEmoji("🔦", "linterna luz flashlight"),
        SearchableEmoji("💰", "dinero bolsa plata billetes money bag cash"),
        SearchableEmoji("💵", "billete dolar dinero plata dollar cash money"),
        SearchableEmoji("💳", "tarjeta credito pago banco sinpe card payment"),
        SearchableEmoji("💸", "dinero volando gasto pagar money wings"),
        SearchableEmoji("📈", "grafica subir exito finanzas chart up stonks"),
        SearchableEmoji("📅", "calendario fecha cita evento calendar date"),
        SearchableEmoji("⏰", "alarma reloj hora despertar alarm clock"),
        SearchableEmoji("⏱️", "cronometro tiempo rapido stopwatch timer"),
        SearchableEmoji("⏳", "reloj arena esperar tiempo hourglass wait"),
        SearchableEmoji("🔑", "llave acceso secreto abrir key"),
        SearchableEmoji("🔒", "candado cerrado privado seguro lock private"),
        SearchableEmoji("🔓", "candado abierto desbloqueado unlock"),
        SearchableEmoji("💣", "bomba explotar mensaje bomba bomb"),
        SearchableEmoji("🧨", "dinamita petardo bomba firecracker"),
        SearchableEmoji("📚", "libros estudiar leer escuela books study"),
        SearchableEmoji("📝", "nota escribir lista memo note write"),
        SearchableEmoji("📎", "clip adjuntar archivo paperclip attach"),
        SearchableEmoji("🔔", "campana notificacion aviso alerta bell notification"),
        SearchableEmoji("🔕", "silencio sin notificaciones muted bell"),
        SearchableEmoji("📣", "megafono anuncio voz megaphone"),
        SearchableEmoji("🛒", "carrito compras supermercado shopping cart"),
        SearchableEmoji("💊", "pastilla medicina salud pill medicine"),
        SearchableEmoji("🩺", "doctor medico salud stethoscope"),
        SearchableEmoji("🛠️", "herramientas arreglar soporte tools fix"),

        // Symbols & Numbers
        SearchableEmoji("✅", "check listo correcto si aprobado check done yes"),
        SearchableEmoji("☑️", "check casilla listo checkbox"),
        SearchableEmoji("❌", "equis error no cancelar mal cross no wrong"),
        SearchableEmoji("❓", "pregunta duda interrogacion question"),
        SearchableEmoji("❗", "exclamacion alerta importante exclamation alert"),
        SearchableEmoji("⚠️", "advertencia cuidado peligro alerta warning"),
        SearchableEmoji("🚫", "prohibido bloquear no stop prohibited"),
        SearchableEmoji("♻️", "reciclar verde ambiente recycle"),
        SearchableEmoji("➕", "mas sumar agregar plus add"),
        SearchableEmoji("➖", "menos restar minus"),
        SearchableEmoji("⬆️", "flecha arriba up arrow"),
        SearchableEmoji("⬇️", "flecha abajo down arrow"),
        SearchableEmoji("⬅️", "flecha izquierda left arrow"),
        SearchableEmoji("➡️", "flecha derecha right arrow"),
        SearchableEmoji("🔄", "recargar actualizar sincronizar refresh sync"),
        SearchableEmoji("🔴", "circulo rojo punto red circle"),
        SearchableEmoji("🟢", "circulo verde activo online green circle"),
        SearchableEmoji("🔵", "circulo azul blue circle"),
        SearchableEmoji("🟡", "circulo amarillo yellow circle"),
        SearchableEmoji("🟣", "circulo morado purple circle"),
        SearchableEmoji("⚫", "circulo negro black circle"),
        SearchableEmoji("⚪", "circulo blanco white circle"),
        SearchableEmoji("1️⃣", "uno numero 1 one"),
        SearchableEmoji("2️⃣", "dos numero 2 two"),
        SearchableEmoji("3️⃣", "tres numero 3 three"),
        SearchableEmoji("4️⃣", "cuatro numero 4 four"),
        SearchableEmoji("5️⃣", "cinco numero 5 five"),
        SearchableEmoji("🔟", "diez numero 10 ten"),
        SearchableEmoji("🆕", "nuevo new"),
        SearchableEmoji("🆘", "ayuda emergencia sos help"),
        SearchableEmoji("🆒", "genial cool"),
        SearchableEmoji("🆗", "ok bien listo"),

        // Popular Flags
        SearchableEmoji("🇨🇷", "bandera costa rica tico pura vida flag cr"),
        SearchableEmoji("🇲🇽", "bandera mexico mexicano flag mx"),
        SearchableEmoji("🇨🇴", "bandera colombia flag co"),
        SearchableEmoji("🇦🇷", "bandera argentina flag ar"),
        SearchableEmoji("🇪🇸", "bandera espana espanol flag es spain"),
        SearchableEmoji("🇺🇸", "bandera estados unidos usa eeuu flag us"),
        SearchableEmoji("🇵🇦", "bandera panama flag pa"),
        SearchableEmoji("🇳🇮", "bandera nicaragua flag ni"),
        SearchableEmoji("🇬🇹", "bandera guatemala flag gt"),
        SearchableEmoji("🇸🇻", "bandera el salvador flag sv"),
        SearchableEmoji("🇭🇳", "bandera honduras flag hn"),
        SearchableEmoji("🇨🇱", "bandera chile flag cl"),
        SearchableEmoji("🇵🇪", "bandera peru flag pe"),
        SearchableEmoji("🇧🇷", "bandera brasil brazil flag br"),
        SearchableEmoji("🇻🇪", "bandera venezuela flag ve"),
        SearchableEmoji("🇪🇨", "bandera ecuador flag ec"),
        SearchableEmoji("🇺🇾", "bandera uruguay flag uy"),
        SearchableEmoji("🇵🇾", "bandera paraguay flag py"),
        SearchableEmoji("🇩🇴", "bandera republica dominicana flag do"),
        SearchableEmoji("🇵🇷", "bandera puerto rico flag pr"),
        SearchableEmoji("🇨🇺", "bandera cuba flag cu"),
        SearchableEmoji("🇨🇦", "bandera canada flag ca"),
        SearchableEmoji("🇬🇧", "bandera reino unido inglaterra uk flag gb"),
        SearchableEmoji("🇫🇷", "bandera francia france flag fr"),
        SearchableEmoji("🇮🇹", "bandera italia italy flag it"),
        SearchableEmoji("🇩🇪", "bandera alemania germany flag de"),
        SearchableEmoji("🇵🇹", "bandera portugal flag pt"),
        SearchableEmoji("🇯🇵", "bandera japon japan flag jp"),
        SearchableEmoji("🇰🇷", "bandera corea sur korea flag kr"),
        SearchableEmoji("🏁", "bandera meta carrera checkered flag"),
        SearchableEmoji("🚩", "bandera roja alerta red flag"),
        SearchableEmoji("🏳️", "bandera blanca rendirse white flag")
    )

    fun search(query: String): List<String> {
        val normalized = normalizeEmojiSearchQuery(query)
        if (normalized.isEmpty()) return emptyList()
        val queryTokens = normalized.split(' ').filter { it.isNotEmpty() }

        val ranked = ArrayList<Pair<Int, String>>()
        for (entry in entries) {
            if (entry.emoji == query.trim()) {
                ranked.add(0 to entry.emoji)
                continue
            }

            val allTokensMatch = queryTokens.all { qToken ->
                entry.normalizedKeywords.contains(qToken) ||
                    matchesUnicodeName(entry.emoji, qToken)
            }
            if (!allTokensMatch) continue

            val score = when {
                entry.keywordTokens.any { it == normalized } -> 1
                queryTokens.all { qToken -> entry.keywordTokens.any { it == qToken } } -> 2
                queryTokens.all { qToken -> entry.keywordTokens.any { it.startsWith(qToken) } } -> 3
                else -> 4
            }
            ranked.add(score to entry.emoji)
        }

        return ranked
            .sortedBy { it.first }
            .map { it.second }
            .distinct()
    }

    val categories: List<EmojiCategorySection> by lazy {
        val all = entries.map { it.emoji }
        fun sliceBetween(startEmoji: String, nextStartEmoji: String?): List<String> {
            val startIdx = all.indexOf(startEmoji).takeIf { it >= 0 } ?: return emptyList()
            val endIdx = if (nextStartEmoji == null) {
                all.size
            } else {
                all.indexOf(nextStartEmoji).takeIf { it > startIdx } ?: all.size
            }
            return all.subList(startIdx, endIdx)
        }
        listOf(
            EmojiCategorySection(
                id = "smileys",
                titleEs = "Caritas y emociones",
                iconEmoji = "😀",
                emojis = sliceBetween("😀", "❤️")
            ),
            EmojiCategorySection(
                id = "hearts",
                titleEs = "Corazones y amor",
                iconEmoji = "❤️",
                emojis = sliceBetween("❤️", "👋")
            ),
            EmojiCategorySection(
                id = "people",
                titleEs = "Personas y gestos",
                iconEmoji = "👋",
                emojis = sliceBetween("👋", "🐶")
            ),
            EmojiCategorySection(
                id = "nature",
                titleEs = "Animales y naturaleza",
                iconEmoji = "🐶",
                emojis = sliceBetween("🐶", "🍎")
            ),
            EmojiCategorySection(
                id = "food",
                titleEs = "Comida y bebida",
                iconEmoji = "🍔",
                emojis = sliceBetween("🍎", "⚽")
            ),
            EmojiCategorySection(
                id = "activities",
                titleEs = "Actividades y música",
                iconEmoji = "⚽",
                emojis = sliceBetween("⚽", "🚗")
            ),
            EmojiCategorySection(
                id = "travel",
                titleEs = "Viajes y lugares",
                iconEmoji = "✈️",
                emojis = sliceBetween("🚗", "📱")
            ),
            EmojiCategorySection(
                id = "objects",
                titleEs = "Objetos",
                iconEmoji = "💡",
                emojis = sliceBetween("📱", "✅")
            ),
            EmojiCategorySection(
                id = "symbols",
                titleEs = "Símbolos",
                iconEmoji = "✅",
                emojis = sliceBetween("✅", "🇨🇷")
            ),
            EmojiCategorySection(
                id = "flags",
                titleEs = "Banderas",
                iconEmoji = "🇨🇷",
                emojis = sliceBetween("🇨🇷", null)
            )
        ).filter { it.emojis.isNotEmpty() }
    }

    private fun matchesUnicodeName(emoji: String, normalizedToken: String): Boolean {
        if (normalizedToken.length < 3) return false
        val cp = Character.codePointAt(emoji, 0)
        val unicodeName = Character.getName(cp)?.lowercase(Locale.ROOT) ?: return false
        return unicodeName.contains(normalizedToken)
    }
}
