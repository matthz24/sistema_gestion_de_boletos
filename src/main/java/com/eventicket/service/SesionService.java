package com.eventicket.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

/** Cierra las sesiones abiertas de un usuario (por ejemplo al desactivarlo o eliminarlo). */
@Service
@RequiredArgsConstructor
public class SesionService {

    private final SessionRegistry sessionRegistry;

    public void expirarSesiones(String correo) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails detalles
                    && detalles.getUsername().equalsIgnoreCase(correo)) {
                sessionRegistry.getAllSessions(principal, false)
                        .forEach(SessionInformation::expireNow);
            }
        }
    }
}
