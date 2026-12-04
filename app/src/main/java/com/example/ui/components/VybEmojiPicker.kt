package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class VybEmojiCategory(
    val id: String,
    val icon: String,
    val label: String,
    val emojis: List<String>
)

val VYB_EMOJI_CATEGORIES: List<VybEmojiCategory> = listOf(
    VybEmojiCategory(
        id = "populares",
        icon = "🔥",
        label = "Populares",
        emojis = listOf(
            "🔥", "❤️", "😂", "🙌", "😍", "🤙", "👏", "✨",
            "🤩", "😎", "🥳", "💯", "🫶", "🙏", "🎉", "💪",
            "😁", "🤣", "🥰", "😮", "😢", "😡", "👀", "⚡",
            "🇨🇷", "🌴", "🌊", "☀️", "☕", "💚", "💙", "💜",
            "🥹", "🤯", "🫡", "🫠", "🤝", "✌️", "👌", "💥"
        )
    ),
    VybEmojiCategory(
        id = "caras",
        icon = "😀",
        label = "Caras",
        emojis = listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
            "🙂", "🙃", "🫠", "😉", "😊", "😇", "🥰", "😍",
            "🤩", "😘", "😗", "☺️", "😚", "😙", "🥲", "😋",
            "😛", "😜", "🤪", "😝", "🤑", "🤗", "🤭", "🫢",
            "🫣", "🤫", "🤔", "🫡", "🤐", "🤨", "😐", "😑",
            "😶", "🫥", "😶‍🌫️", "😏", "😒", "🙄", "😬", "😮‍💨",
            "🤥", "😌", "😔", "😪", "🤤", "😴", "😷", "🤒",
            "🤕", "🤢", "🤮", "🤧", "🥵", "🥶", "🥴", "😵",
            "😵‍💫", "🤯", "🤠", "🥳", "🥸", "😎", "🤓", "🧐",
            "😕", "🫤", "😟", "🙁", "☹️", "😮", "😯", "😲",
            "😳", "🥺", "🥹", "😦", "😧", "😨", "😰", "😥",
            "😢", "😭", "😱", "😖", "😣", "😞", "😓", "😩",
            "😫", "🥱", "😤", "😡", "😠", "🤬", "😈", "👿",
            "💀", "☠️", "💩", "🤡", "👹", "👺", "👻", "👽",
            "👾", "🤖", "😺", "😸", "😹", "😻", "😼", "😽",
            "🙀", "😿", "😾"
        )
    ),
    VybEmojiCategory(
        id = "gestos",
        icon = "👋",
        label = "Gestos y Personas",
        emojis = listOf(
            "👋", "🤚", "🖐️", "✋", "🖖", "🫱", "🫲", "🫳",
            "🫴", "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤟",
            "🤘", "🤙", "👈", "👉", "👆", "🖕", "👇", "☝️",
            "🫵", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏",
            "🙌", "🫶", "👐", "🤲", "🤝", "🙏", "✍️", "💅",
            "🤳", "💪", "🦾", "🦵", "🦶", "👂", "🦻", "👃",
            "🧠", "🫀", "🫁", "🦷", "🦴", "👀", "👁️", "👅",
            "👄", "🫦", "💋", "👶", "👧", "🧒", "👦", "👩",
            "🧑", "👨", "👵", "🧓", "👴", "👮", "🕵️", "💂",
            "🥷", "👷", "🫅", "🤴", "👸", "👳", "👲", "🧕",
            "🤵", "👰", "🤰", "🤱", "👼", "🎅", "🤶", "🦸",
            "🦹", "🧙", "🧚", "🧛", "🧜", "🧝", "🧞", "🧟",
            "💆", "💇", "🚶", "🧍", "🧎", "🏃", "💃", "🕺",
            "👯", "🧖", "🧗", "🤸", "🏋️", "🚴", "🧘", "🫂"
        )
    ),
    VybEmojiCategory(
        id = "animales",
        icon = "🦥",
        label = "Animales y Natura",
        emojis = listOf(
            "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼",
            "🐻‍❄️", "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵",
            "🙈", "🙉", "🙊", "🐒", "🐔", "🐧", "🐦", "🐤",
            "🐣", "🐥", "🦆", "🦅", "🦉", "🦇", "🐺", "🐗",
            "🐴", "🦄", "🐝", "🪱", "🐛", "🦋", "🐌", "🐞",
            "🐜", "🪰", "🪲", "🪳", "🦟", "🦗", "🕷️", "🦂",
            "🐢", "🐍", "🦎", "🦖", "🦕", "🐙", "🦑", "🦐",
            "🦞", "🦀", "🐡", "🐠", "🐟", "🐬", "🐳", "🐋",
            "🦈", "🐊", "🐅", "🐆", "🦓", "🦍", "🦧", "🦣",
            "🐘", "🦛", "🦏", "🐪", "🐫", "🦒", "🦘", "🦬",
            "🐃", "🐂", "🐄", "🐎", "🐖", "🐏", "🐑", "🦙",
            "🐐", "🦌", "🐕", "🐩", "🦮", "🐈", "🐓", "🦃",
            "🦚", "🦜", "🦢", "🦩", "🕊️", "🐇", "🦝", "🦨",
            "🦡", "🦫", "🦦", "🦥", "🐁", "🐀", "🐿️", "🦔",
            "🌵", "🎄", "🌲", "🌳", "🌴", "🪴", "🌱", "🌿",
            "☘️", "🍀", "🎍", "🎋", "🍃", "🍂", "🍁", "🍄",
            "💐", "🌷", "🌹", "🥀", "🌺", "🌸", "🌼", "🌻",
            "🌞", "🌝", "🌛", "🌜", "🌑", "🌕", "🌍", "🌎",
            "🌏", "🪐", "💫", "⭐", "🌟", "✨", "⚡", "☄️",
            "💥", "🔥", "🌪️", "🌈", "☀️", "🌤️", "⛅", "☁️",
            "🌧️", "⛈️", "🌩️", "❄️", "☃️", "💨", "💧", "🌊"
        )
    ),
    VybEmojiCategory(
        id = "comida",
        icon = "☕",
        label = "Comida",
        emojis = listOf(
            "🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇",
            "🍓", "🫐", "🍈", "🍒", "🍑", "🥭", "🍍", "🥥",
            "🥝", "🍅", "🍆", "🥑", "🥦", "🥬", "🥒", "🌶️",
            "🫑", "🌽", "🥕", "🫒", "🧄", "🧅", "🥔", "🍠",
            "🥐", "🥯", "🍞", "🥖", "🥨", "🧀", "🥚", "🍳",
            "🧈", "🥞", "🧇", "🥓", "🥩", "🍗", "🍖", "🦴",
            "🌭", "🍔", "🍟", "🍕", "🫓", "🥪", "🥙", "🧆",
            "🌮", "🌯", "🫔", "🥗", "🥘", "🫕", "🥫", "🍝",
            "🍜", "🍲", "🍛", "🍣", "🍱", "🥟", "🍤", "🍙",
            "🍚", "🍘", "🍥", "🥠", "🍢", "🍡", "🍧", "🍨",
            "🍦", "🥧", "🧁", "🍰", "🎂", "🍮", "🍭", "🍬",
            "🍫", "🍿", "🍩", "🍪", "🌰", "🥜", "🫘", "🍯",
            "🥛", "🍼", "🫖", "☕", "🍵", "🧃", "🥤", "🧋",
            "🍶", "🍺", "🍻", "🥂", "🍷", "🥃", "🍸", "🍹",
            "🧉", "🍾", "🧊", "🥄", "🍴", "🍽️", "🥣", "🥡"
        )
    ),
    VybEmojiCategory(
        id = "viajes",
        icon = "✈️",
        label = "Viajes y Lugares",
        emojis = listOf(
            "🚗", "🚕", "🚙", "🚌", "🚎", "🏎️", "🚓", "🚑",
            "🚒", "🚐", "🛻", "🚚", "🚛", "🚜", "🏍️", "🛵",
            "🚲", "🛴", "🛹", "🛼", "🚏", "🛣️", "🛤️", "⛽",
            "🚨", "🚥", "🚦", "🛑", "🚧", "⚓", "⛵", "🛶",
            "🚤", "🛳️", "⛴️", "🛥️", "🚢", "✈️", "🛩️", "🛫",
            "🛬", "🪂", "💺", "🚁", "🚟", "🚠", "🚡", "🛰️",
            "🚀", "🛸", "🛎️", "🧳", "⌛", "⏳", "⌚", "⏰",
            "⏱️", "⏲️", "🕰️", "🗺️", "🧭", "🏔️", "⛰️", "🌋",
            "🗻", "🏕️", "🏖️", "🏜️", "🏝️", "🏞️", "🏟️", "🏛️",
            "🏗️", "🧱", "🪨", "🪵", "🛖", "🏘️", "🏚️", "🏠",
            "🏡", "🏢", "🏣", "🏥", "🏦", "🏨", "🏩", "🏪",
            "🏫", "🏬", "🏭", "🏯", "🏰", "💒", "🗼", "🗽",
            "⛪", "🕌", "🛕", "🕍", "⛩️", "🕋", "⛲", "⛺",
            "🌁", "🌃", "🏙️", "🌄", "🌅", "🌆", "🌇", "🌉"
        )
    ),
    VybEmojiCategory(
        id = "actividades",
        icon = "⚽",
        label = "Actividades",
        emojis = listOf(
            "⚽", "🏀", "🏈", "⚾", "🥎", "🎾", "🏐", "🏉",
            "🥏", "🎱", "🪀", "🏓", "🏸", "🏒", "🏑", "🥍",
            "🏏", "🪃", "🥅", "⛳", "🪁", "🏹", "🎣", "🤿",
            "🥊", "🥋", "🎽", "🛹", "🛼", "🛷", "⛸️", "🥌",
            "🎿", "⛷️", "🏂", "🪂", "🏋️", "🤼", "🤸", "⛹️",
            "🤺", "🤾", "🏌️", "🏇", "🧘", "🏄", "🏊", "🤽",
            "🚣", "🧗", "🚵", "🚴", "🏆", "🥇", "🥈", "🥉",
            "🏅", "🎖️", "🏵️", "🎗️", "🎫", "🎟️", "🎪", "🤹",
            "🎭", "🩰", "🎨", "🎬", "🎤", "🎧", "🎼", "🎹",
            "🥁", "🪘", "🎷", "🎺", "🪗", "🎸", "🪕", "🎻",
            "🎲", "♟️", "🎯", "🎳", "🎮", "🎰", "🧩", "🎉",
            "🎊", "🎈", "🎀", "🎁", "🪅", "🪩", "🎇", "🎆"
        )
    ),
    VybEmojiCategory(
        id = "objetos",
        icon = "📸",
        label = "Objetos",
        emojis = listOf(
            "📱", "📲", "💻", "⌨️", "🖥️", "🖨️", "🖱️", "🖲️",
            "🕹️", "🗜️", "💽", "💾", "💿", "📀", "📼", "📷",
            "📸", "📹", "🎥", "📽️", "🎞️", "📞", "☎️", "📟",
            "📠", "📺", "📻", "🎙️", "🎚️", "🎛️", "🧭", "⏱️",
            "📡", "🔋", "🪫", "🔌", "💡", "🔦", "🕯️", "🧯",
            "🛢️", "💸", "💵", "💴", "💶", "💷", "🪙", "💰",
            "💳", "💎", "⚖️", "🪜", "🧰", "🪛", "🔧", "🔨",
            "⚒️", "🛠️", "⛏️", "🪚", "🔩", "⚙️", "🧱", "🧲",
            "🔫", "💣", "🧨", "🪓", "🔪", "🗡️", "⚔️", "🛡️",
            "🔮", "🧿", "🪬", "💈", "⚗️", "🔭", "🔬", "🕳️",
            "🩹", "🩺", "💊", "💉", "🩸", "🧬", "🦠", "🧫",
            "🧪", "🌡️", "🧹", "🪠", "🧺", "🧻", "🚽", "🚿",
            "🛁", "🧼", "🪥", "🧽", "🪣", "🧴", "🔑", "🗝️",
            "🚪", "🪑", "🛋️", "🛏️", "🧸", "🖼️", "🛍️", "🛒",
            "🎁", "🎈", "🎀", "✉️", "📩", "📨", "📧", "💌",
            "📦", "📫", "📝", "📁", "📂", "📅", "📆", "📇",
            "📈", "📉", "📊", "📋", "📌", "📍", "📎", "🖇️",
            "📏", "📐", "✂️", "🗃️", "🗄️", "🗑️", "🔒", "🔓",
            "🔏", "🔐", "🔍", "🔎", "📚", "📖", "🔖", "🏷️"
        )
    ),
    VybEmojiCategory(
        id = "simbolos",
        icon = "❤️",
        label = "Símbolos",
        emojis = listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
            "🤎", "💔", "❤️‍🔥", "❤️‍🩹", "❣️", "💕", "💞", "💓",
            "💗", "💖", "💘", "💝", "💟", "☮️", "✝️", "☪️",
            "🕉️", "☸️", "✡️", "🔯", "🕎", "☯️", "☦️", "🛐",
            "⛎", "♈", "♉", "♊", "♋", "♌", "♍", "♎",
            "♏", "♐", "♑", "♒", "♓", "🆔", "⚛️", "🉑",
            "☢️", "☣️", "📴", "📳", "🈶", "🈚", "🈸", "🈺",
            "🈷️", "✴️", "🆚", "💮", "🉐", "㊙️", "㊗️", "🈴",
            "🈵", "🈹", "🈲", "🅰️", "🅱️", "🆎", "🆑", "🅾️",
            "🆘", "❌", "⭕", "🛑", "⛔", "📛", "🚫", "💯",
            "💢", "♨️", "🚷", "🚯", "🚳", "🚱", "🔞", "📵",
            "🚭", "❗", "❕", "❓", "❔", "‼️", "⁉️", "🔅",
            "🔆", "〽️", "⚠️", "🚸", "🔱", "⚜️", "🔰", "♻️",
            "✅", "🈯", "💹", "❇️", "✳️", "❎", "🌐", "💠",
            "Ⓜ️", "🌀", "💤", "🏧", "🚾", "♿", "🅿️", "🛗",
            "🈳", "🈂️", "🛂", "🛃", "🛄", "🛅", "🚹", "🚺",
            "🚼", "⚧️", "🚻", "🚮", "🎦", "📶", "🛜", "🈁",
            "🔣", "ℹ️", "🔤", "🔡", "🔠", "🆖", "🆗", "🆙",
            "🆒", "🆕", "🆓", "0️⃣", "1️⃣", "2️⃣", "3️⃣", "4️⃣",
            "5️⃣", "6️⃣", "7️⃣", "8️⃣", "9️⃣", "🔟", "🔢", "#️⃣",
            "*️⃣", "⏏️", "▶️", "⏸️", "⏯️", "⏹️", "⏺️", "⏭️",
            "⏮️", "⏩", "⏪", "⏫", "⏬", "◀️", "🔼", "🔽",
            "➡️", "⬅️", "⬆️", "⬇️", "↗️", "↘️", "↙️", "↖️",
            "↕️", "↔️", "↪️", "↩️", "⤴️", "⤵️", "🔀", "🔁",
            "🔂", "🔄", "🔃", "🎵", "🎶", "➕", "➖", "➗",
            "✖️", "🟰", "♾️", "💲", "💱", "™️", "©️", "®️",
            "〰️", "➰", "➿", "🔚", "🔙", "🔛", "🔝", "🔜",
            "✔️", "☑️", "🔘", "🔴", "🟠", "🟡", "🟢", "🔵",
            "🟣", "⚫", "⚪", "🟤", "🔺", "🔻", "🔸", "🔹",
            "🔶", "🔷", "🔳", "🔲", "▪️", "▫️", "◾", "◽",
            "◼️", "◻️", "🟥", "🟧", "🟨", "🟩", "🟦", "🟪",
            "⬛", "⬜", "🟫", "🔈", "🔇", "🔉", "🔊", "🔔",
            "🔕", "📣", "📢", "💬", "💭", "🗯️", "♠️", "♣️",
            "♥️", "♦️", "🃏", "🎴", "🀄", "🕐", "🕒", "🕕"
        )
    ),
    VybEmojiCategory(
        id = "banderas",
        icon = "🇨🇷",
        label = "Banderas",
        emojis = listOf(
            "🇨🇷", "🇵🇦", "🇳🇮", "🇭🇳", "🇸🇻", "🇬🇹", "🇧🇿", "🇲🇽",
            "🇨🇴", "🇻🇪", "🇪🇨", "🇵🇪", "🇨🇱", "🇦🇷", "🇺🇾", "🇵🇾",
            "🇧🇴", "🇧🇷", "🇩🇴", "🇵🇷", "🇨🇺", "🇯🇲", "🇭🇹", "🇹🇹",
            "🇺🇸", "🇨🇦", "🇪🇸", "🇵🇹", "🇫🇷", "🇮🇹", "🇩🇪", "🇬🇧",
            "🇮🇪", "🇳🇱", "🇧🇪", "🇨🇭", "🇦🇹", "🇸🇪", "🇳🇴", "🇩🇰",
            "🇫🇮", "🇵🇱", "🇬🇷", "🇹🇷", "🇺🇦", "🇯🇵", "🇰🇷", "🇨🇳",
            "🇹🇼", "🇮🇳", "🇹🇭", "🇻🇳", "🇵🇭", "🇮🇩", "🇦🇺", "🇳🇿",
            "🇿🇦", "🇪🇬", "🇲🇦", "🇳🇬", "🇰🇪", "🇦🇪", "🇸🇦", "🇮🇱",
            "🏁", "🚩", "🎌", "🏴", "🏳️", "🏳️‍🌈", "🏳️‍⚧️", "🏴‍☠️"
        )
    )
)

@Composable
fun VybEmojiPickerPanel(
    visible: Boolean,
    onEmojiSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableIntStateOf(0) }
    val gridState = rememberLazyGridState()

    LaunchedEffect(selectedCategory) {
        gridState.scrollToItem(0)
    }

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("vyb_emoji_picker_panel")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    modifier = Modifier.testTag("vyb_emoji_category_tabs")
                ) {
                    itemsIndexed(
                        items = VYB_EMOJI_CATEGORIES,
                        key = { _, cat -> cat.id }
                    ) { idx, cat ->
                        val isSelected = selectedCategory == idx
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = idx },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            ),
                            label = {
                                Text(
                                    text = "${cat.icon} ${cat.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("emoji_cat_${cat.id}")
                        )
                    }
                }

                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 42.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .testTag("vyb_emoji_grid"),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val activeCat = VYB_EMOJI_CATEGORIES[selectedCategory]
                    items(
                        items = activeCat.emojis,
                        key = { emoji -> "${activeCat.id}_$emoji" }
                    ) { emoji ->
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onEmojiSelected(emoji) }
                                .testTag("emoji_cell_$emoji"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = emoji,
                                fontSize = 23.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
