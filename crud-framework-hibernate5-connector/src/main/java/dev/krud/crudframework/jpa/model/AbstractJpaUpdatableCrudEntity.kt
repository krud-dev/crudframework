package dev.krud.crudframework.jpa.model

import dev.krud.crudframework.jpa.ro.AbstractJpaUpdatableCrudRO
import dev.krud.shapeshift.resolver.annotation.MappedField
import org.hibernate.annotations.CreationTimestamp
import java.time.LocalDate
import jakarta.persistence.Column
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.Version

@MappedSuperclass
abstract class AbstractJpaUpdatableCrudEntity : AbstractJpaCrudEntity() {
    @CreationTimestamp
    @Column(nullable = false)
    @MappedField(target = AbstractJpaUpdatableCrudRO::class)
    val creationTime: LocalDate = LocalDate.now()

    @Column(nullable = false)
    @MappedField(target = AbstractJpaUpdatableCrudRO::class)
    var lastUpdateTime: LocalDate = LocalDate.now()

    @Version
    @Column(nullable = false)
    var version: Long? = null
}