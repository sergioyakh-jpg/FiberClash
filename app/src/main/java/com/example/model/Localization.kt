package com.example.model

enum class AppLanguage(val code: String, val label: String) {
    RU("RU", "Русский"),
    IT("IT", "Italiano")
}

object L10n {
    fun t(lang: AppLanguage, ru: String, it: String): String =
        if (lang == AppLanguage.IT) it else ru

    fun darkHumorTip(lang: AppLanguage, seed: Int): String {
        val ruTips = listOf(
            "Заземление? Не слышали, зато электродуга греет до конца смены.",
            "Подрядчик Sirti сэкономил на касках — теперь каски носят только столбы.",
            "Затухание -30 dB: пациент скорее мертв, чем онлайн.",
            "Если кабель не лезет в ПНД-трубу — бери перфоратор и не задавай вопросов.",
            "Пёс Брюс перегрыз магистраль 10G — квартал снова общается записками.",
            "Техника безопасности написана кровью... и актами выполненных работ.",
            "Начальник сказал «срочно за 5 минут» — значит муфта сгорит первой.",
            "Кто не закрыл колодец — того завтра ищут в сводках с фонариком."
        )
        val itTips = listOf(
            "Messa a terra? Mai vista, ma l'arco elettrico ti scalda per tutta la vita!",
            "Sirti ha risparmiato sui caschetti: ora i tombini fanno selezione naturale.",
            "Attenuazione -30 dB: il cliente è tecnicamente vivo, ma ping 9999.",
            "Se il cavo non entra nel corrugato, prendi il Bosch e prega forte.",
            "Il cane Bruce ha morso la dorsale 10G: il quartiere torna ai piccioni.",
            "La sicurezza sul lavoro è scritta col sangue... e con le penali di cantiere.",
            "Il capo dice 'roba da 5 minuti': traduzione, esplode tutto entro sera.",
            "Chi lascia il tombino aperto diventa una leggenda metropolitana del turno."
        )
        val list = if (lang == AppLanguage.IT) itTips else ruTips
        return list[kotlin.math.abs(seed) % list.size]
    }
}
