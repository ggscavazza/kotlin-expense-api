package dev.fuxi.expense.service

import dev.fuxi.expense.domain.Category
import dev.fuxi.expense.domain.CategoryId
import dev.fuxi.expense.domain.DomainException
import dev.fuxi.expense.domain.UserId
import dev.fuxi.expense.persistence.entity.CategoryEntity
import dev.fuxi.expense.persistence.repository.CategoryRepository
import dev.fuxi.expense.persistence.repository.TransactionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CategoryService(
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
) {
    fun list(userId: UserId): List<Category> = categoryRepository.findAllByUserIdOrderByNameAsc(userId.value).map { it.toDomain() }

    @Transactional
    fun create(
        userId: UserId,
        name: String,
    ): Category {
        val normalized = name.trim()
        if (categoryRepository.existsByUserIdAndNameIgnoreCase(userId.value, normalized)) {
            throw DomainException.Conflict("Category '$normalized' already exists.")
        }
        return categoryRepository.save(CategoryEntity(userId = userId.value, name = normalized)).toDomain()
    }

    @Transactional
    fun update(
        userId: UserId,
        categoryId: CategoryId,
        name: String,
    ): Category {
        val entity = findOwned(userId, categoryId)
        val normalized = name.trim()
        if (!entity.name.equals(normalized, ignoreCase = true) &&
            categoryRepository.existsByUserIdAndNameIgnoreCase(userId.value, normalized)
        ) {
            throw DomainException.Conflict("Category '$normalized' already exists.")
        }
        entity.name = normalized
        return categoryRepository.save(entity).toDomain()
    }

    @Transactional
    fun delete(
        userId: UserId,
        categoryId: CategoryId,
    ) {
        val entity = findOwned(userId, categoryId)
        if (transactionRepository.existsByUserIdAndCategoryId(userId.value, categoryId.value)) {
            throw DomainException.Conflict("Cannot delete category '${entity.name}' because it has transactions.")
        }
        categoryRepository.delete(entity)
    }

    private fun findOwned(
        userId: UserId,
        categoryId: CategoryId,
    ): CategoryEntity =
        categoryRepository.findByIdAndUserId(categoryId.value, userId.value)
            ?: throw DomainException.NotFound("Category '${categoryId.value}' not found.")
}

fun CategoryEntity.toDomain(): Category =
    Category(
        id = CategoryId(id),
        userId = UserId(userId),
        name = name,
        isDefault = isDefault,
        createdAt = createdAt,
    )
