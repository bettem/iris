package com.github.bettem.iris.infra.repository;


import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.repository.PasteRepository;
import com.github.bettem.iris.infra.mapper.PasteMapper;
import com.github.bettem.iris.infra.persistence.SqlitePasteEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@ConditionalOnProperty(
        name = "app.database.engine",
        havingValue = "sqlite"
)
@RequiredArgsConstructor
public class SqlitePasteRepository implements PasteRepository {

    private final JdbcTemplate jdbcTemplate;
    private final PasteMapper<SqlitePasteEntity> pasteMapper;

    @Override
    public Optional<Paste> findById(PasteId id) {
        return jdbcTemplate.query(
                """
                        SELECT *
                        FROM pastes
                        WHERE id = ?
                        """,
                (rs, rowNum) -> {
                    SqlitePasteEntity entity = new SqlitePasteEntity(
                            rs.getString("id"),
                            rs.getString("name"),
                            rs.getString("title"),
                            rs.getString("content"),
                            rs.getString("language"),
                            rs.getString("visibility"),
                            rs.getString("password_hash"),
                            rs.getLong("created_at"),
                            rs.getLong("updated_at"),
                            (Long) rs.getObject("expires_at")
                    );
                    return pasteMapper.toDomain(entity);
                },
                id.value()
        ).stream().findFirst();
    }

    @Override
    public Optional<Paste> findByName(String name) {
        return jdbcTemplate.query(
                """
                        SELECT *
                        FROM pastes
                        WHERE name = ?
                        """,
                (rs, rowNum) -> {
                    SqlitePasteEntity entity = new SqlitePasteEntity(
                            rs.getString("id"),
                            rs.getString("name"),
                            rs.getString("title"),
                            rs.getString("content"),
                            rs.getString("language"),
                            rs.getString("visibility"),
                            rs.getString("password_hash"),
                            rs.getLong("created_at"),
                            rs.getLong("updated_at"),
                            (Long) rs.getObject("expires_at")
                    );
                    return pasteMapper.toDomain(entity);
                },
                name
        ).stream().findFirst();
    }

    @Override
    public void save(Paste paste) {
        SqlitePasteEntity entity = pasteMapper.toEntity(paste);
        jdbcTemplate.update(
                """
                        INSERT INTO pastes (
                            id,
                            name,
                            title,
                            content,
                            language,
                            visibility,
                            password_hash,
                            created_at,
                            updated_at,
                            expires_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                entity.id(),
                entity.name(),
                entity.title(),
                entity.content(),
                entity.language(),
                entity.visibility(),
                entity.passwordHash(),
                entity.createdAt(),
                entity.updatedAt(),
                entity.expiresAt()
        );
    }

    @Override
    public int count() {
        return jdbcTemplate.query("SELECT COUNT(*) as cnt FROM pastes", (rs, rn) -> rs.getInt("cnt")).stream().findFirst().orElse(0);
    }
}
