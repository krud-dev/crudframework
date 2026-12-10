package dev.krud.crudframework.jpa.dao

import dev.krud.crudframework.modelfilter.FilterField
import dev.krud.crudframework.modelfilter.enums.FilterFieldDataType
import dev.krud.crudframework.modelfilter.enums.FilterFieldOperation
import jakarta.persistence.criteria.CriteriaBuilder
import jakarta.persistence.criteria.Expression
import jakarta.persistence.criteria.From
import jakarta.persistence.criteria.Join
import jakarta.persistence.criteria.Path
import jakarta.persistence.criteria.Predicate
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify

/**
 * Pins the criteria calls each [FilterFieldOperation] makes, so a JPA / Hibernate upgrade that changes the
 * criteria API (or how Kotlin resolves its overloads) shows up as a failing test instead of a changed query.
 */
class FilterFieldPredicateBuilderOperationsTest {
    private val cb = mock<CriteriaBuilder>()
    private val from = mock<From<Any, Any>>()
    private val path = mock<Path<Any>>()
    private val predicate = mock<Predicate>()

    init {
        doReturn(path).`when`(from).get<Any>("field")
    }

    @Test
    fun `Equal uses equal with value1`() {
        doReturn(predicate).`when`(cb).equal(path, "a")
        assertSame(predicate, build(FilterFieldOperation.Equal, "a"))
    }

    @Test
    fun `EqualIgnoreCase compares lower of path with the lowercased value`() {
        val lower = mock<Expression<String>>()
        doReturn(lower).`when`(cb).lower(any())
        doReturn(predicate).`when`(cb).equal(lower, "abc")
        assertSame(predicate, build(FilterFieldOperation.EqualIgnoreCase, "AbC"))
    }

    @Test
    fun `NotEqual uses notEqual with value1`() {
        doReturn(predicate).`when`(cb).notEqual(path, "a")
        assertSame(predicate, build(FilterFieldOperation.NotEqual, "a"))
    }

    @Test
    fun `NotEqualIgnoreCase compares lower of path with the lowercased value`() {
        val lower = mock<Expression<String>>()
        doReturn(lower).`when`(cb).lower(any())
        doReturn(predicate).`when`(cb).notEqual(lower, "abc")
        assertSame(predicate, build(FilterFieldOperation.NotEqualIgnoreCase, "ABC"))
    }

    @Test
    fun `In passes every value as one list`() {
        val inPredicate = mock<CriteriaBuilder.In<Any>>()
        doReturn(inPredicate).`when`(cb).`in`(path)
        doReturn(inPredicate).`when`(inPredicate).value(any<Any>())

        assertSame(inPredicate, build(FilterFieldOperation.In, "a", "b"))
        verify(inPredicate).value(eq<Any>(listOf("a", "b")))
    }

    @Test
    fun `NotIn negates the in predicate`() {
        val inPredicate = mock<CriteriaBuilder.In<Any>>()
        doReturn(inPredicate).`when`(cb).`in`(path)
        doReturn(inPredicate).`when`(inPredicate).value(any<Any>())
        doReturn(predicate).`when`(cb).not(inPredicate)

        assertSame(predicate, build(FilterFieldOperation.NotIn, "a", "b"))
        verify(inPredicate).value(eq<Any>(listOf("a", "b")))
    }

    @Test
    fun `GreaterThan uses greaterThan`() {
        doReturn(predicate).`when`(cb).greaterThan(any<Expression<Comparable<Any>>>(), any<Comparable<Any>>())
        assertSame(predicate, buildInt(FilterFieldOperation.GreaterThan, 5))
        verify(cb).greaterThan(eq(path as Expression<Comparable<Any>>), eq(5 as Comparable<Any>))
    }

    @Test
    fun `GreaterEqual uses greaterThanOrEqualTo`() {
        doReturn(predicate).`when`(cb).greaterThanOrEqualTo(any<Expression<Comparable<Any>>>(), any<Comparable<Any>>())
        assertSame(predicate, buildInt(FilterFieldOperation.GreaterEqual, 5))
        verify(cb).greaterThanOrEqualTo(eq(path as Expression<Comparable<Any>>), eq(5 as Comparable<Any>))
    }

    @Test
    fun `LowerThan uses lessThan`() {
        doReturn(predicate).`when`(cb).lessThan(any<Expression<Comparable<Any>>>(), any<Comparable<Any>>())
        assertSame(predicate, buildInt(FilterFieldOperation.LowerThan, 5))
        verify(cb).lessThan(eq(path as Expression<Comparable<Any>>), eq(5 as Comparable<Any>))
    }

    @Test
    fun `LowerEqual uses lessThanOrEqualTo`() {
        doReturn(predicate).`when`(cb).lessThanOrEqualTo(any<Expression<Comparable<Any>>>(), any<Comparable<Any>>())
        assertSame(predicate, buildInt(FilterFieldOperation.LowerEqual, 5))
        verify(cb).lessThanOrEqualTo(eq(path as Expression<Comparable<Any>>), eq(5 as Comparable<Any>))
    }

    @Test
    fun `Between uses between with value1 and value2`() {
        doReturn(predicate).`when`(cb).between(any<Expression<Comparable<Any>>>(), any<Comparable<Any>>(), any<Comparable<Any>>())
        assertSame(predicate, buildInt(FilterFieldOperation.Between, 1, 9))
        verify(cb).between(eq(path as Expression<Comparable<Any>>), eq(1 as Comparable<Any>), eq(9 as Comparable<Any>))
    }

    @Test
    fun `Contains on a plain string field uses like with the value wrapped in percent signs`() {
        doReturn(String::class.java).`when`(path).javaType
        val literal = mock<Expression<String>>()
        doReturn(literal).`when`(cb).literal("%abc%")
        doReturn(predicate).`when`(cb).like(path as Expression<String>, literal)

        assertSame(predicate, build(FilterFieldOperation.Contains, "abc"))
    }

    @Test
    fun `Contains on a json collection field uses JSON_CONTAINS of JSON_QUOTE equal to 1`() {
        doReturn(List::class.java).`when`(path).javaType
        val literal = mock<Expression<String>>()
        val quoted = mock<Expression<String>>()
        val contains = mock<Expression<Integer>>()
        doReturn(literal).`when`(cb).literal("abc")
        doReturn(quoted).`when`(cb).function("JSON_QUOTE", String::class.java, literal)
        doReturn(contains).`when`(cb).function("JSON_CONTAINS", Integer::class.java, path, quoted)
        doReturn(predicate).`when`(cb).equal(contains, 1)

        assertSame(predicate, build(FilterFieldOperation.Contains, "abc"))
    }

    @Test
    fun `IsNull and IsNotNull use isNull and isNotNull`() {
        val notNull = mock<Predicate>()
        doReturn(predicate).`when`(cb).isNull(path)
        doReturn(notNull).`when`(cb).isNotNull(path)

        assertSame(predicate, build(FilterFieldOperation.IsNull))
        assertSame(notNull, build(FilterFieldOperation.IsNotNull))
    }

    @Test
    fun `IsEmpty and IsNotEmpty use isEmpty and isNotEmpty`() {
        val notEmpty = mock<Predicate>()
        doReturn(predicate).`when`(cb).isEmpty(any<Expression<Collection<*>>>())
        doReturn(notEmpty).`when`(cb).isNotEmpty(any<Expression<Collection<*>>>())

        assertSame(predicate, build(FilterFieldOperation.IsEmpty))
        assertSame(notEmpty, build(FilterFieldOperation.IsNotEmpty))
    }

    @Test
    fun `And, Or and Not combine their children`() {
        val childA = mock<Predicate>()
        val childB = mock<Predicate>()
        val and = mock<Predicate>()
        val or = mock<Predicate>()
        val not = mock<Predicate>()
        doReturn(childA).`when`(cb).isNull(path)
        doReturn(childB).`when`(cb).isNotNull(path)
        doReturn(and).`when`(cb).and(childA, childB)
        doReturn(or).`when`(cb).or(childA, childB)
        doReturn(not).`when`(cb).not(childA)
        val children = listOf(
            FilterField("field", FilterFieldOperation.IsNull, FilterFieldDataType.String),
            FilterField("field", FilterFieldOperation.IsNotNull, FilterFieldDataType.String)
        )

        assertSame(and, FilterFieldPredicateBuilder.toPredicate(cb, junction(FilterFieldOperation.And, children), from))
        assertSame(or, FilterFieldPredicateBuilder.toPredicate(cb, junction(FilterFieldOperation.Or, children), from))
        assertSame(not, FilterFieldPredicateBuilder.toPredicate(cb, junction(FilterFieldOperation.Not, children), from))
    }

    @Test
    fun `Noop is literal true equal to literal false`() {
        val trueLiteral = mock<Expression<Boolean>>()
        val falseLiteral = mock<Expression<Boolean>>()
        doReturn(trueLiteral).`when`(cb).literal(true)
        doReturn(falseLiteral).`when`(cb).literal(false)
        doReturn(predicate).`when`(cb).equal(trueLiteral, falseLiteral)

        assertSame(predicate, build(FilterFieldOperation.Noop))
    }

    @Test
    fun `a slash in a dotted path joins one more association`() {
        val orderJoin = mock<Join<Any, Any>>()
        val customerJoin = mock<Join<Any, Any>>()
        val nested = mock<Path<Any>>()
        doReturn(emptySet<Join<Any, *>>()).`when`(from).joins
        doReturn(emptySet<Join<Any, *>>()).`when`(orderJoin).joins
        doReturn(orderJoin).`when`(from).join<Any, Any>("order")
        doReturn(customerJoin).`when`(orderJoin).join<Any, Any>("customer")
        doReturn(nested).`when`(customerJoin).get<Any>("id")

        assertSame(nested, FilterFieldPredicateBuilder.resolveExpression(from, "order/customer.id"))
    }

    private fun build(operation: FilterFieldOperation, vararg values: Any) =
        FilterFieldPredicateBuilder.toPredicate(cb, FilterField("field", operation, FilterFieldDataType.String, *values), from)

    private fun buildInt(operation: FilterFieldOperation, vararg values: Any) =
        FilterFieldPredicateBuilder.toPredicate(cb, FilterField("field", operation, FilterFieldDataType.Integer, *values), from)

    private fun junction(operation: FilterFieldOperation, children: List<FilterField>) =
        FilterField().apply {
            this.operation = operation
            this.children = children
        }
}
