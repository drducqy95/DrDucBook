package com.script.rhino

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mozilla.javascript.Context
import org.mozilla.javascript.ScriptableObject
import java.io.ObjectInputStream
import java.lang.reflect.Member

class RhinoSandboxSecurityTest {

    @Test
    fun blocksDangerousClassNames() {
        val blocked = listOf(
            "java.lang.Runtime",
            "java.lang.ProcessBuilder",
            "java.lang.ProcessImpl",
            "java.lang.UNIXProcess",
            "java.lang.Class",
            "java.lang.ClassLoader",
            "java.net.URLClassLoader",
            "java.io.File",
            "java.io.FileInputStream",
            "java.io.FileOutputStream",
            "java.io.RandomAccessFile",
            "java.io.ObjectInputStream",
            "java.nio.file.Files",
            "java.nio.file.Paths",
            "java.lang.reflect.Method",
            "java.lang.invoke.MethodHandles",
            "sun.misc.Unsafe",
            "dalvik.system.DexClassLoader",
            "cn.hutool.core.util.RuntimeUtil",
            "cn.hutool.core.util.ReflectUtil",
            "io.legado.app.data.AppDatabase",
            "io.legado.app.data.dao.BookDao",
            "com.script.rhino.RhinoClassShutter",
            "org.mozilla.javascript.Context",
            "okio.JvmSystemFileSystem",
            "okio.Path",
        )
        blocked.forEach { className ->
            assertFalse("Expected blocked: $className", RhinoClassShutter.visibleToScripts(className))
        }
    }

    @Test
    fun allowsSafeStandardLibraryClasses() {
        val allowed = listOf(
            "java.lang.String",
            "java.lang.StringBuilder",
            "java.lang.Math",
            "java.util.ArrayList",
            "java.util.HashMap",
        )
        allowed.forEach { className ->
            assertTrue("Expected allowed: $className", RhinoClassShutter.visibleToScripts(className))
        }
    }

    @Test
    fun blocksProtectedClassReferences() {
        val blockedClasses = listOf(
            Class::class.java,
            ClassLoader::class.java,
            Member::class.java,
            ObjectInputStream::class.java,
            okio.Path::class.java,
            android.content.Context::class.java,
        )
        blockedClasses.forEach { clazz ->
            assertFalse("Expected class blocked: ${clazz.name}", RhinoClassShutter.visibleToScripts(clazz))
        }
    }

    @Test
    fun blocksSystemExitLoadAndLoadLibraryViaWrapper() {
        val cx = Context.enter()
        try {
            cx.isInterpretedMode = true
            cx.setClassShutter(RhinoClassShutter)
            val scope = cx.initStandardObjects()
            val wrappedSystem = RhinoClassShutter.wrapJavaClass(scope, System::class.java)
            ScriptableObject.putProperty(scope, "SafeSystem", wrappedSystem)

            val forbiddenMethods = listOf("exit", "load", "loadLibrary")
            forbiddenMethods.forEach { method ->
                val value = cx.evaluateString(scope, "typeof SafeSystem.$method", "test", 1, null)
                assertTrue("Expected SafeSystem.$method hidden, got $value", value == "undefined")
            }
        } finally {
            Context.exit()
        }
    }
}
