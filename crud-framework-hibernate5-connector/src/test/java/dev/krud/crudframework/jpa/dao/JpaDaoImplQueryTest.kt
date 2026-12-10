package dev.krud.crudframework.jpa.dao

import dev.krud.crudframework.model.BaseCrudEntity
import dev.krud.crudframework.modelfilter.DynamicModelFilter
import dev.krud.crudframework.modelfilter.FilterField
import dev.krud.crudframework.modelfilter.OrderDTO
import dev.krud.crudframework.modelfilter.enums.FilterFieldDataType
import dev.krud.crudframework.modelfilter.enums.FilterFieldOperation
import jakarta.persistence.EntityManager
import jakarta.persistence.TypedQuery
import jakarta.persistence.criteria.CriteriaBuilder
import jakarta.persistence.criteria.CriteriaQuery
import jakarta.persistence.criteria.Expression
import jakarta.persistence.criteria.Order
import jakarta.persistence.criteria.Path
import jakarta.persistence.criteria.Predicate
import jakarta.persistence.criteria.Root
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mockingDetails
import org.mockito.kotlin.any
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify

/**
 * The read, count and save paths of [JpaDaoImpl] against a mocked JPA API: which criteria are built, which limits
 * are set, and the merge / flush / refresh order of a save.
 */
class JpaDaoImplQueryTest {
    private val root = mock<Root<Any>>()
    private val idPath = mock<Path<Any>>()
    private val namePath = mock<Path<Any>>()
    private val criteriaQuery = mock<CriteriaQuery<Any>>()
    private val criteriaBuilder = mock<CriteriaBuilder>()
    private val typedQuery = mock<TypedQuery<Any>>()
    private val entityManager = mock<EntityManager>()
    private val subject = JpaDaoImpl()

    @BeforeEach
    fun setUp() {
        doReturn(criteriaBuilder).`when`(entityManager).criteriaBuilder
        doReturn(criteriaQuery).`when`(criteriaBuilder).createQuery()
        doReturn(root).`when`(criteriaQuery).from(any<Class<*>>())
        doReturn(setOf(root)).`when`(criteriaQuery).roots
        doReturn(idPath).`when`(root).get<Any>("id")
        doReturn(namePath).`when`(root).get<Any>("name")
        doReturn(typedQuery).`when`(entityManager).createQuery(criteriaQuery)
        JpaDaoImpl::class.java.getDeclaredField("entityManager").apply {
            isAccessible = true
            set(subject, entityManager)
        }
    }

    @Test
    fun `index applies filter fields, orders and limits and returns the result list`() {
        val predicate = mock<Predicate>()
        val order = mock<Order>()
        val entities = mutableListOf<Any>(TestEntity())
        doReturn(predicate).`when`(criteriaBuilder).equal(namePath, "x")
        doReturn(order).`when`(criteriaBuilder).desc(namePath)
        doReturn(entities).`when`(typedQuery).resultList
        val filter = DynamicModelFilter(
            start = 20,
            limit = 10,
            orders = mutableListOf(OrderDTO("name", true)),
            filterFields = mutableListOf(FilterField("name", FilterFieldOperation.Equal, FilterFieldDataType.String, "x"))
        )

        val result = subject.index(filter, TestEntity::class.java)

        assertSame(entities, result)
        verify(criteriaQuery).from(TestEntity::class.java)
        verify(criteriaQuery).where(predicate)
        verify(criteriaQuery).orderBy(listOf(order))
        verify(typedQuery).firstResult = 20
        verify(typedQuery).maxResults = 10
    }

    @Test
    fun `index without filter fields, orders or limits adds none of them`() {
        doReturn(mutableListOf<Any>()).`when`(typedQuery).resultList

        subject.index(DynamicModelFilter(), TestEntity::class.java)

        val queryCalls = mockingDetails(criteriaQuery).invocations.map { it.method.name }
        assertFalse("where" in queryCalls, "where was called: $queryCalls")
        assertFalse("orderBy" in queryCalls, "orderBy was called: $queryCalls")
        verify(typedQuery, never()).firstResult = anyInt()
        verify(typedQuery, never()).maxResults = anyInt()
    }

    @Test
    fun `an order without a field is skipped and ascending uses asc`() {
        val order = mock<Order>()
        doReturn(order).`when`(criteriaBuilder).asc(namePath)
        doReturn(mutableListOf<Any>()).`when`(typedQuery).resultList
        val filter = DynamicModelFilter(orders = mutableListOf(OrderDTO(null, true), OrderDTO("name", false)))

        subject.index(filter, TestEntity::class.java)

        verify(criteriaQuery).orderBy(listOf(order))
    }

    @Test
    fun `indexCount selects count of id over the same filter and ignores limits`() {
        val predicate = mock<Predicate>()
        val count = mock<Expression<Long>>()
        doReturn(predicate).`when`(criteriaBuilder).equal(namePath, "x")
        doReturn(count).`when`(criteriaBuilder).count(idPath)
        doReturn(7L).`when`(typedQuery).singleResult
        val filter = DynamicModelFilter(
            start = 20,
            limit = 10,
            filterFields = mutableListOf(FilterField("name", FilterFieldOperation.Equal, FilterFieldDataType.String, "x"))
        )

        val result = subject.indexCount(filter, TestEntity::class.java)

        assertEquals(7L, result)
        verify(criteriaQuery).where(predicate)
        verify(criteriaQuery).select(count)
        verify(typedQuery, never()).firstResult = anyInt()
        verify(typedQuery, never()).maxResults = anyInt()
    }

    @Test
    fun `saveOrUpdate merges, flushes and refreshes the merged instance`() {
        val entity = TestEntity()
        val merged = TestEntity()
        doReturn(merged).`when`(entityManager).merge(entity)

        val result = subject.saveOrUpdate(entity)

        assertSame(merged, result)
        inOrder(entityManager) {
            verify(entityManager).merge(entity)
            verify(entityManager).flush()
            verify(entityManager).refresh(merged)
        }
    }

    @Test
    fun `saveOrUpdate of a list merges all, flushes once, then refreshes each merged instance`() {
        val first = TestEntity()
        val second = TestEntity()
        val mergedFirst = TestEntity()
        val mergedSecond = TestEntity()
        doReturn(mergedFirst).`when`(entityManager).merge(first)
        doReturn(mergedSecond).`when`(entityManager).merge(second)

        val result = subject.saveOrUpdate(mutableListOf(first, second))

        assertEquals(listOf(mergedFirst, mergedSecond), result)
        inOrder(entityManager) {
            verify(entityManager).merge(first)
            verify(entityManager).merge(second)
            verify(entityManager).flush()
            verify(entityManager).refresh(mergedFirst)
            verify(entityManager).refresh(mergedSecond)
        }
    }

    @Test
    fun `hardDeleteById finds the entity and removes it`() {
        val entity = TestEntity()
        doReturn(entity).`when`(entityManager).find(TestEntity::class.java, 5L)

        subject.hardDeleteById(5L, TestEntity::class.java)

        verify(entityManager).remove(entity)
    }

    class TestEntity : BaseCrudEntity<Long>() {
        override var id: Long = 0L
        override fun exists(): Boolean = false
    }
}
