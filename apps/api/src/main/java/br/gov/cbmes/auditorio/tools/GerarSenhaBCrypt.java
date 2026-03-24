package br.gov.cbmes.auditorio.tools;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class GerarSenhaBCrypt {
    public static void main(String[] args) {
        if (args == null || args.length == 0 || args[0] == null || args[0].isBlank()) {
            throw new IllegalArgumentException("Informe a senha desejada como primeiro argumento.");
        }
        String senha = args[0];
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        System.out.println(encoder.encode(senha));
    }
}
