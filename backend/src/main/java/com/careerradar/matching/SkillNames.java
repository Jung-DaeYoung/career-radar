package com.careerradar.matching;

import java.util.Locale;
import java.util.Map;

/** One spelling per skill, so "SpringBoot", "스프링부트" and "spring boot" compare equal. */
public final class SkillNames {

    // ponytail: static map; move to a table when users need to add their own aliases
    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("springboot", "spring boot"), Map.entry("스프링부트", "spring boot"), Map.entry("스프링 부트", "spring boot"),
            Map.entry("spring framework", "spring"), Map.entry("스프링", "spring"),
            Map.entry("자바", "java"), Map.entry("파이썬", "python"), Map.entry("코틀린", "kotlin"),
            Map.entry("js", "javascript"), Map.entry("자바스크립트", "javascript"),
            Map.entry("ts", "typescript"), Map.entry("타입스크립트", "typescript"),
            Map.entry("react.js", "react"), Map.entry("reactjs", "react"), Map.entry("리액트", "react"),
            Map.entry("vue.js", "vue"), Map.entry("vuejs", "vue"), Map.entry("node.js", "node"), Map.entry("nodejs", "node"),
            Map.entry("next.js", "next"), Map.entry("nextjs", "next"),
            Map.entry("k8s", "kubernetes"), Map.entry("쿠버네티스", "kubernetes"), Map.entry("도커", "docker"),
            Map.entry("amazon web services", "aws"), Map.entry("mysql8", "mysql"), Map.entry("postgres", "postgresql"),
            Map.entry("c#", "csharp"), Map.entry("c++", "cpp"), Map.entry("golang", "go"),
            Map.entry("안드로이드", "android"), Map.entry("깃", "git"), Map.entry("리눅스", "linux"));

    private SkillNames() {}

    /** Whether the text names this skill, by its canonical spelling or any alias of it. */
    public static boolean mentionedIn(String text, String skill) {
        String t = text.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        String canonical = normalize(skill);
        if (!canonical.isEmpty() && t.contains(canonical)) return true;
        return ALIASES.entrySet().stream().anyMatch(e -> e.getValue().equals(canonical) && t.contains(e.getKey()));
    }

    public static String normalize(String name) {
        if (name == null) return "";
        String n = name.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return ALIASES.getOrDefault(n, n);
    }
}
