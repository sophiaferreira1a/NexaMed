package br.pucminas.hospital.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class FiltroOrdenacao {

    private FiltroOrdenacao() {
    }

    public static <T> List<T> filtrar(List<T> lista, Predicate<? super T> criterio) {
        if (lista == null) {
            return new ArrayList<>();
        }
        if (criterio == null) {
            return new ArrayList<>(lista);
        }
        return lista.stream().filter(criterio).collect(Collectors.toList());
    }

    public static <T> List<T> ordenar(List<T> lista, Comparator<? super T> comparador) {
        if (lista == null) {
            return new ArrayList<>();
        }
        List<T> copia = new ArrayList<>(lista);
        if (comparador != null) {
            copia.sort(comparador);
        }
        return copia;
    }

    public static <T, R> List<R> mapear(List<T> lista, Function<? super T, ? extends R> funcao) {
        if (lista == null) {
            return new ArrayList<>();
        }
        return lista.stream().<R>map(funcao).collect(Collectors.toList());
    }

    public static <T> void paraCada(List<T> lista, Consumer<? super T> acao) {
        if (lista != null && acao != null) {
            lista.forEach(acao);
        }
    }

    public static <T, K> Map<K, List<T>> agrupar(List<T> lista, Function<? super T, ? extends K> chave) {
        if (lista == null) {
            return Collections.emptyMap();
        }
        return lista.stream().collect(Collectors.groupingBy(chave));
    }

    public static <T, K> Map<K, Long> contarPor(List<T> lista, Function<? super T, ? extends K> chave) {
        if (lista == null) {
            return Collections.emptyMap();
        }
        return lista.stream().collect(Collectors.groupingBy(chave, Collectors.counting()));
    }

    @SafeVarargs
    public static <T> Predicate<T> todos(Predicate<T>... criterios) {
        Predicate<T> resultado = t -> true;
        for (Predicate<T> c : criterios) {
            if (c != null) {
                resultado = resultado.and(c);
            }
        }
        return resultado;
    }
}
