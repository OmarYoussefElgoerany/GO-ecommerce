package com.go.go_ecommerce.catalog.repository;

import com.go.go_ecommerce.catalog.entity.Category;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    boolean existsByParentId(Long parentId);

    /**
     * Returns {@code true} when {@code categoryId} is {@code candidateParentId} itself or one of its ancestors,
     * i.e. assigning {@code candidateParentId} as the parent of {@code categoryId} would create a cycle.
     */
    @Query(
            value = """
                    WITH RECURSIVE ancestors(id, parent_id) AS (
                        SELECT c.id, c.parent_id FROM categories c WHERE c.id = :candidateParentId
                        UNION
                        SELECT c.id, c.parent_id FROM categories c JOIN ancestors a ON c.id = a.parent_id
                    )
                    SELECT EXISTS (SELECT 1 FROM ancestors WHERE id = :categoryId)
                    """,
            nativeQuery = true)
    boolean wouldCreateCycle(
            @Param("candidateParentId") Long candidateParentId, @Param("categoryId") Long categoryId);

    /**
     * Active categories whose entire ancestor chain is active, ordered for stable tree rendering.
     */
    @Query(
            value = """
                    WITH RECURSIVE visible AS (
                        SELECT c.* FROM categories c WHERE c.parent_id IS NULL AND c.is_active
                        UNION ALL
                        SELECT c.* FROM categories c JOIN visible v ON c.parent_id = v.id WHERE c.is_active
                    )
                    SELECT * FROM visible ORDER BY position, id
                    """,
            nativeQuery = true)
    List<Category> findVisibleTree();

    /**
     * IDs of the given category and its visible (active-chain) descendants; empty if the root itself is not visible.
     */
    @Query(
            value = """
                    WITH RECURSIVE visible AS (
                        SELECT c.id, c.parent_id, c.is_active FROM categories c WHERE c.parent_id IS NULL AND c.is_active
                        UNION ALL
                        SELECT c.id, c.parent_id, c.is_active FROM categories c
                            JOIN visible v ON c.parent_id = v.id WHERE c.is_active
                    ),
                    subtree AS (
                        SELECT v.id FROM visible v WHERE v.id = :rootId
                        UNION ALL
                        SELECT v.id FROM visible v JOIN subtree s ON v.parent_id = s.id
                    )
                    SELECT id FROM subtree
                    """,
            nativeQuery = true)
    List<Long> findVisibleSubtreeIds(@Param("rootId") Long rootId);

    Optional<Category> findBySlug(String slug);

    List<Category> findAllByParentIdAndActiveTrueOrderByPositionAscIdAsc(Long parentId);

    List<Category> findAllByIdIn(List<Long> ids);
}
