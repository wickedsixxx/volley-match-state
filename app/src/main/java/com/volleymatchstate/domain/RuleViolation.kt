package com.volleymatchstate.domain

/** Reason why an event is rejected. [message] is shown to the scorer. */
sealed class RuleViolation(val message: String) {
    data object SetAlreadyFinished : RuleViolation("Set bitti. Devam etmek için sonraki sete geçin.")
    data object SetNotFinished : RuleViolation("Set henüz bitmedi.")
    data object MatchAlreadyFinished : RuleViolation("Maç bitti.")
    data object InvalidSetterPosition : RuleViolation("Pasör pozisyonu 1 ile 6 arasında olmalı.")

    data object LineupIncomplete :
        RuleViolation("Değişiklik için önce 6 oyunculu başlangıç dizilişini girin.")
    data object LineupLocked :
        RuleViolation("Bu sette değişiklik yapıldı, başlangıç dizilişi artık değiştirilemez.")
    data object DuplicateNumber : RuleViolation("Aynı forma numarası birden fazla kez girilemez.")
    data class InvalidNumber(val number: Int) :
        RuleViolation("Geçersiz forma numarası: $number (1-99 olmalı).")
    data class NotInRoster(val number: Int) :
        RuleViolation("$number numaralı oyuncu takım listesinde yok.")
    data class LiberoNotAllowed(val number: Int) :
        RuleViolation("$number numara libero; ilk altıda veya oyuncu değişikliğinde kullanılamaz.")

    data object SubstitutionLimitReached :
        RuleViolation("Bu sette $MAX_SUBSTITUTIONS_PER_SET oyuncu değişikliği hakkı da kullanıldı.")
    data class StarterAlreadyReturned(val starter: Int) : RuleViolation(
        "15.6: $starter numaralı başlangıç oyuncusu bu sette bir kez çıkıp geri girdi. " +
            "Bu pozisyonda başka değişiklik yapılamaz.",
    )
    data class OnlyStarterMayReturn(val starter: Int, val substitute: Int) : RuleViolation(
        "15.6.2: $substitute numaralı yedek yalnızca $starter numaralı oyuncuyla değiştirilebilir.",
    )
    data class StarterOnlyOwnPosition(val number: Int) : RuleViolation(
        "15.6.1: $number numara başlangıç dizilişinde; yalnızca kendi pozisyonuna dönebilir.",
    )
    data class SubstituteAlreadyUsed(val number: Int) : RuleViolation(
        "15.6.2: $number numaralı yedek bu sette oyuna girme hakkını kullandı.",
    )
}
