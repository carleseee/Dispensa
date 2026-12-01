package com.carlese.dispensa.app.data.security

class HouseKeyUnavailableException : IllegalStateException(
    "In attesa della chiave di sicurezza della casa. Apri l'app da un altro membro per autorizzare questo dispositivo e riprova."
)
