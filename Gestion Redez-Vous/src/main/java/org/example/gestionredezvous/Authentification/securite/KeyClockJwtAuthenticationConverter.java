package org.example.gestionredezvous.Authentification.securite;

import lombok.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class KeyClockJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(@NonNull Jwt source) {
        return new JwtAuthenticationToken(source,
                Stream.concat(
                        new JwtGrantedAuthoritiesConverter().convert(source).stream(),
                        convertAuthorities(source).stream()

                ).collect(Collectors.toSet())
                );
    }
    private Collection<GrantedAuthority> convertAuthorities(Jwt jwt) {
        Collection<String>roles;
        Map<String,Collection<String>> map = new HashMap<>();
        if(jwt.getClaim("realm_access")==null){
            return Set.of();
        }
        map=jwt.getClaim("realm_access");
        roles=map.get("roles");
        return roles.stream().map(s ->  new SimpleGrantedAuthority("ROLE_"+s)).collect(Collectors.toList());

    }
}
