package dev.krud.crudframework.jpa.association

import dev.krud.crudframework.model.BaseCrudEntity
import jakarta.persistence.CascadeType
import jakarta.persistence.EntityManager
import jakarta.persistence.ManyToMany
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import org.hibernate.Session
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify

class ReadOnlyAssociationsPersistentHooksTest {
    private val session = mock<Session>()
    private val entityManager = mock<EntityManager>()
    private val subject = ReadOnlyAssociationsPersistentHooks()

    @BeforeEach
    fun setUp() {
        doReturn(session).`when`(entityManager).unwrap(Session::class.java)
        ReadOnlyAssociationsPersistentHooks::class.java.getDeclaredField("entityManager").apply {
            isAccessible = true
            set(subject, entityManager)
        }
    }

    @Test
    fun `onUpdate marks non cascading associations read only through the hibernate session`() {
        val parent = Other()
        val child = Other()
        val entity = TestEntity().apply {
            this.parent = parent
            this.children = mutableListOf(child)
        }

        subject.onUpdate(entity)

        verify(session).setReadOnly(parent, true)
        verify(session).setReadOnly(child, true)
    }

    @Test
    fun `onUpdateFrom does the same as onUpdate`() {
        val parent = Other()
        subject.onUpdateFrom(TestEntity().apply { this.parent = parent }, Any())

        verify(session).setReadOnly(parent, true)
    }

    @Test
    fun `associations that cascade merge or all, nulls and plain fields are left alone`() {
        val entity = TestEntity().apply {
            this.parent = null
            this.cascadeMerge = Other()
            this.cascadeAll = mutableListOf(Other())
        }

        subject.onUpdate(entity)

        verify(session, never()).setReadOnly(any(), any())
    }

    class Other : BaseCrudEntity<Long>() {
        override var id: Long = 0L
        override fun exists(): Boolean = true
    }

    class TestEntity : BaseCrudEntity<Long>() {
        override var id: Long = 0L
        override fun exists(): Boolean = true

        var name: String = "plain field"

        @ManyToOne
        var parent: Other? = null

        @OneToMany
        var children: MutableList<Other> = mutableListOf()

        @ManyToOne(cascade = [CascadeType.MERGE])
        var cascadeMerge: Other? = null

        @ManyToMany(cascade = [CascadeType.ALL])
        var cascadeAll: MutableList<Other> = mutableListOf()
    }
}
