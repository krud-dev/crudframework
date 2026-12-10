package dev.krud.crudframework.exception

import dev.krud.crudframework.crud.exception.CrudCreateException
import dev.krud.crudframework.crud.exception.CrudException
import dev.krud.crudframework.crud.exception.CrudReadException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory
import strikt.api.expectThat
import strikt.assertions.isA
import strikt.assertions.isEqualTo
import strikt.assertions.isSameInstanceAs

/**
 * [WrapExceptionAspect] through a real Spring AOP proxy: method-level and type-level [WrapException], the
 * exception that already has the wanted type, and the message given to an exception that had none.
 */
class WrapExceptionAspectTest {
    interface Service {
        fun typeLevel(): String
        fun methodLevel(): String
        fun alreadyWrapped(): String
        fun nullPointer(): String
        fun noMessage(): String
        fun ok(): String
    }

    @WrapException(CrudException::class)
    open class ServiceImpl : Service {
        override fun typeLevel(): String = throw IllegalStateException("type level")

        @WrapException(CrudCreateException::class)
        override fun methodLevel(): String = throw IllegalStateException("method level")

        override fun alreadyWrapped(): String = throw CrudReadException("already")

        override fun nullPointer(): String = throw NullPointerException()

        override fun noMessage(): String = throw IllegalArgumentException()

        override fun ok(): String = "ok"
    }

    /** A class proxy, as Spring Boot creates by default: the aspect reads the annotations from the proxied class. */
    private val proxy: Service = AspectJProxyFactory(ServiceImpl()).run {
        isProxyTargetClass = true
        addAspect(WrapExceptionAspect())
        getProxy<ServiceImpl>()
    }

    @Test
    fun `type level annotation wraps the exception and keeps its message and cause`() {
        val e = assertThrows<CrudException> { proxy.typeLevel() }
        expectThat(e.message).isEqualTo("type level")
        expectThat(e.cause).isA<IllegalStateException>()
    }

    @Test
    fun `method level annotation wins over the type level one`() {
        val e = assertThrows<CrudException> { proxy.methodLevel() }
        expectThat(e).isA<CrudCreateException>()
        expectThat(e.message).isEqualTo("method level")
    }

    @Test
    fun `an exception that already is of the wanted type is rethrown as is`() {
        val e = assertThrows<CrudException> { proxy.alreadyWrapped() }
        expectThat(e).isA<CrudReadException>()
        expectThat(e.cause).isEqualTo(null)
    }

    @Test
    fun `a null pointer without a message becomes Null pointer`() {
        val e = assertThrows<CrudException> { proxy.nullPointer() }
        expectThat(e.message).isEqualTo("Null pointer")
        expectThat(e.cause).isA<NullPointerException>()
    }

    @Test
    fun `any other exception without a message becomes No message`() {
        val e = assertThrows<CrudException> { proxy.noMessage() }
        expectThat(e.message).isEqualTo("No message")
    }

    @Test
    fun `a call that does not throw returns its value`() {
        expectThat(proxy.ok()).isSameInstanceAs("ok")
    }
}
