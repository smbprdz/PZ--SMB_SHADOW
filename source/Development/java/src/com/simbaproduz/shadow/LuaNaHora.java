package com.simbaproduz.shadow;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Set;
import se.krka.kahlua.integration.annotations.LuaMethod;
import se.krka.kahlua.integration.expose.LuaJavaClassExposer;
import se.krka.kahlua.vm.KahluaTable;
import zombie.Lua.LuaManager;

final class LuaNaHora {
    private LuaNaHora() {
    }

    static int entregar(String prefixo, Object... superficies) {
        KahluaTable lua = LuaManager.env;
        LuaJavaClassExposer expositor = LuaManager.exposer;
        if (lua == null || expositor == null) {
            return 0;
        }
        Set<String> minhas = new HashSet<>();
        int entregues = 0;
        for (Object superficie : superficies) {
            Class<?> classe = superficie instanceof Class<?> c ? c : superficie.getClass();
            for (Method metodo : classe.getMethods()) {
                LuaMethod marca = metodo.getAnnotation(LuaMethod.class);
                if (marca == null || !marca.global()) {
                    continue;
                }
                String nome = marca.name().isEmpty() ? metodo.getName() : marca.name();
                if (lua.rawget(nome) != null && !minhas.contains(nome)) {
                    continue;
                }
                minhas.add(nome);
                if (Modifier.isStatic(metodo.getModifiers())) {
                    expositor.exposeGlobalClassFunction(lua, classe, metodo, nome);
                } else {
                    expositor.exposeGlobalObjectFunction(lua, superficie, metodo, nome);
                }
                entregues++;
            }
        }
        if (entregues > 0) {
            System.out.println(prefixo + "the Lua was already built when this jar arrived: " + entregues + " functions delivered now");
        }
        return entregues;
    }
}
