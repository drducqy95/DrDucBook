package io.legado.app.help.vbook

import org.mozilla.javascript.Context
import org.mozilla.javascript.IdFunctionObject
import org.mozilla.javascript.IdScriptableObject
import org.mozilla.javascript.NativeArray
import org.mozilla.javascript.Scriptable
import org.mozilla.javascript.Undefined

/**
 * Rhino ScriptableObject implementation of vBook's `JSBridge` interface.
 * Matches `kc8.java` in the official vBook 1.0.9 architecture.
 *
 * Exposes a single native method `execFunction(data)` where `data` is an array:
 * `["FunctionName", arg1, arg2, ...]`
 */
class VbookJsBridgeObject(
    private val dispatcher: VbookBridgeDispatcher
) : IdScriptableObject() {

    init {
        activatePrototypeMap(MAX_PROTOTYPE_ID)
    }

    companion object {
        private const val CLASS_NAME = "JSBridge"
        private const val ID_EXEC_FUNCTION = 1
        private const val MAX_PROTOTYPE_ID = 2
        private const val FUNCTION_EXEC_FUNCTION = "execFunction"
    }

    override fun getClassName(): String = CLASS_NAME

    override fun findPrototypeId(name: String?): Int {
        return if (name == FUNCTION_EXEC_FUNCTION) ID_EXEC_FUNCTION else 0
    }

    override fun initPrototypeId(id: Int) {
        if (id == ID_EXEC_FUNCTION) {
            initPrototypeMethod(CLASS_NAME, id, FUNCTION_EXEC_FUNCTION, 1)
        } else {
            throw IllegalArgumentException("Unknown prototype ID: $id")
        }
    }

    override fun getDefaultValue(typeHint: Class<*>?): Any {
        return "[object $CLASS_NAME]"
    }

    override fun execIdCall(
        f: IdFunctionObject?,
        cx: Context?,
        scope: Scriptable?,
        thisObj: Scriptable?,
        args: Array<out Any?>?
    ): Any? {
        if (f == null || !f.hasTag(CLASS_NAME)) {
            return super.execIdCall(f, cx, scope, thisObj, args)
        }
        if (f.methodId() != ID_EXEC_FUNCTION) {
            return Undefined.instance
        }

        val firstArg = args?.getOrNull(0)
        if (firstArg !is NativeArray) {
            return Undefined.instance
        }

        val argList = ArrayList<Any?>()
        var functionName = ""
        val length = firstArg.size

        for (i in 0 until length) {
            val element = firstArg[i]
            val javaVal = if (element != null && element != Undefined.instance) {
                Context.jsToJava(element, Any::class.java)
            } else {
                null
            }
            if (i == 0) {
                functionName = javaVal?.toString().orEmpty()
            } else {
                argList.add(javaVal)
            }
        }

        val safeContext = cx as? SafeContext
        val result = if (safeContext != null) {
            safeContext.withoutTimeoutAccounting {
                dispatcher.dispatch(functionName, argList.toTypedArray())
            }
        } else {
            dispatcher.dispatch(functionName, argList.toTypedArray())
        }
        return when {
            result == null -> Undefined.instance
            result is String || result is Number || result is Boolean || result is Scriptable -> result
            else -> Context.javaToJS(result, scope ?: this)
        }
    }
}
