package dev.krud.crudframework.jpa.config

import dev.krud.crudframework.crud.cache.adapter.inmemory.InMemoryCacheManagerAdapter
import dev.krud.crudframework.crud.cache.CacheManagerAdapter
import dev.krud.crudframework.crud.handler.CrudDao
import dev.krud.crudframework.crud.handler.CrudHandler
import dev.krud.crudframework.crud.handler.CrudHelper
import dev.krud.crudframework.crud.handler.CrudReadHandler
import dev.krud.crudframework.crud.handler.CrudCreateHandler
import dev.krud.crudframework.crud.handler.CrudUpdateHandler
import dev.krud.crudframework.crud.handler.CrudDeleteHandler
import dev.krud.crudframework.crud.handler.krud.KrudRegistry
import dev.krud.crudframework.crud.handler.CrudSecurityHandler
import dev.krud.crudframework.exception.WrapExceptionAspect
import dev.krud.crudframework.jpa.annotation.EnableJpaCrud
import dev.krud.crudframework.jpa.association.ReadOnlyAssociationsPersistentHooks
import dev.krud.crudframework.jpa.dao.JpaDaoImpl
import dev.krud.crudframework.jpa.lazyinitializer.LazyInitializerPersistentHooks
import jakarta.persistence.EntityManager
import jakarta.persistence.EntityManagerFactory
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.springframework.context.annotation.AnnotationConfigApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import strikt.api.expectThat
import strikt.assertions.hasSize
import strikt.assertions.isA
import strikt.assertions.isEqualTo

/**
 * The whole bean graph that `@EnableJpaCrud` brings in starts in a plain Spring context, with the `@PersistenceContext`
 * entity manager injected. Catches a Spring / Boot upgrade that breaks the framework's wiring (configuration
 * classes, conditions, injection) before it reaches an application.
 */
class EnableJpaCrudContextTest {
    @Configuration
    @EnableJpaCrud
    open class App {
        @Bean
        open fun entityManagerFactory(): EntityManagerFactory = mock()
    }

    @Test
    fun `EnableJpaCrud starts every framework bean`() {
        AnnotationConfigApplicationContext(App::class.java).use { context ->
            expectThat(context.getBeanNamesForType(CrudHandler::class.java).size).isEqualTo(1)
            expectThat(context.getBeanNamesForType(CrudHelper::class.java).size).isEqualTo(1)
            expectThat(context.getBeanNamesForType(CrudReadHandler::class.java).size).isEqualTo(1)
            expectThat(context.getBeanNamesForType(CrudCreateHandler::class.java).size).isEqualTo(1)
            expectThat(context.getBeanNamesForType(CrudUpdateHandler::class.java).size).isEqualTo(1)
            expectThat(context.getBeanNamesForType(CrudDeleteHandler::class.java).size).isEqualTo(1)
            expectThat(context.getBeanNamesForType(CrudSecurityHandler::class.java).size).isEqualTo(1)
            expectThat(context.getBeanNamesForType(KrudRegistry::class.java).size).isEqualTo(1)
            expectThat(context.getBeanNamesForType(WrapExceptionAspect::class.java).size).isEqualTo(1)
            expectThat(context.getBeanNamesForType(LazyInitializerPersistentHooks::class.java).size).isEqualTo(1)
            expectThat(context.getBeanNamesForType(ReadOnlyAssociationsPersistentHooks::class.java).size).isEqualTo(1)
            expectThat(context.getBean(CacheManagerAdapter::class.java)).isA<InMemoryCacheManagerAdapter>()
            expectThat(context.getBeansOfType(CrudDao::class.java).values.toList()).hasSize(1)

            val dao = context.getBean(CrudDao::class.java)
            expectThat(dao).isA<JpaDaoImpl>()
            val entityManager = JpaDaoImpl::class.java.getDeclaredField("entityManager").run {
                isAccessible = true
                get(dao)
            }
            expectThat(entityManager).isA<EntityManager>()
        }
    }
}
