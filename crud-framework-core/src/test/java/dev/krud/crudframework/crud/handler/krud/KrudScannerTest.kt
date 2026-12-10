package dev.krud.crudframework.crud.handler.krud

import dev.krud.crudframework.crud.handler.CrudCreateHandler
import dev.krud.crudframework.crud.handler.CrudDeleteHandler
import dev.krud.crudframework.crud.handler.CrudReadHandler
import dev.krud.crudframework.crud.handler.CrudUpdateHandler
import dev.krud.crudframework.model.BaseCrudEntity
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Import
import org.springframework.test.context.junit.jupiter.SpringExtension
import strikt.api.expect
import strikt.assertions.isEqualTo

@EnableKrud
private class App

private class Entity : BaseCrudEntity<Int>() {
    override var id: Int = 1

    override fun getCacheKey(): String? = ""

    override fun exists(): Boolean = true
}

@ExtendWith(SpringExtension::class)
@Import(App::class)
class KrudScannerTest {
    @MockitoBean
    private lateinit var crudCreateHandler: CrudCreateHandler

    @MockitoBean
    private lateinit var crudReadHandler: CrudReadHandler

    @MockitoBean
    private lateinit var crudUpdateHandler: CrudUpdateHandler

    @MockitoBean
    private lateinit var crudDeleteHandler: CrudDeleteHandler

    @MockitoBean
    private lateinit var krudRegistry: KrudRegistry

    @Autowired
    private lateinit var applicationContext: ApplicationContext

    @Test
    fun `scanner should create beans for each entity in package`() {
        val beans = applicationContext.getBeansOfType(Krud::class.java)
        val firstBean = beans.values.first()
        expect {
            that(beans.size).isEqualTo(1)
            that(firstBean.entityClazz).isEqualTo(Entity::class.java)
            that(beans["entityKrud"]).isEqualTo(firstBean)
        }
    }
}