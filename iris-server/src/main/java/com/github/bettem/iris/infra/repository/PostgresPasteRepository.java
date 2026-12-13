package com.github.bettem.iris.infra.repository;


import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.id.PasteName;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.model.PasteFileSummary;
import com.github.bettem.iris.domain.model.PasteSummary;
import com.github.bettem.iris.domain.repository.PasteRepository;
import com.github.bettem.iris.infra.mapper.PasteMapper;
import com.github.bettem.iris.infra.persistence.PostgresPasteEntity;
import com.github.bettem.iris.infra.persistence.PostgresPasteFileEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Repository
@ConditionalOnProperty(
        name = "app.database.engine",
        havingValue = "postgresql"
)
@RequiredArgsConstructor
public class PostgresPasteRepository implements PasteRepository {

    private final JdbcTemplate jdbcTemplate;
    private final PasteMapper<PostgresPasteEntity> pasteMapper;

    @Override
    public Optional<Paste> findById(PasteId id) {
        return findOne("id", id.value());
    }

    @Override
    public Optional<Paste> findByName(String name) {
        return findOne("name", name);
    }

    private Optional<Paste> findOne(String column, String value) {
        return jdbcTemplate.query(
                """
                        SELECT id, name, title, visibility, password_hash, created_at, updated_at, expires_at
                        FROM pastes
                        WHERE %s = ?
                        """.formatted(column),
                (rs, rowNum) -> new PostgresPasteEntity(
                        rs.getString("id"),
                        rs.getString("name"),
                        rs.getString("title"),
                        rs.getString("visibility"),
                        rs.getString("password_hash"),
                        rs.getLong("created_at"),
                        rs.getLong("updated_at"),
                        (Long) rs.getObject("expires_at"),
                        List.of()
                ),
                value
        ).stream().findFirst()
                // Not nested in the row mapper: SQLite's pool has a single connection.
                .map(paste -> new PostgresPasteEntity(
                        paste.id(),
                        paste.name(),
                        paste.title(),
                        paste.visibility(),
                        paste.passwordHash(),
                        paste.createdAt(),
                        paste.updatedAt(),
                        paste.expiresAt(),
                        findFiles(paste.id())
                ))
                .map(pasteMapper::toDomain);
    }

    private List<PostgresPasteFileEntity> findFiles(String pasteId) {
        return jdbcTemplate.query(
                """
                        SELECT seq, title, language, content
                        FROM paste_files
                        WHERE paste_id = ?
                        ORDER BY seq
                        """,
                (rs, rowNum) -> new PostgresPasteFileEntity(
                        rs.getInt("seq"),
                        rs.getString("title"),
                        rs.getString("language"),
                        rs.getString("content")
                ),
                pasteId
        );
    }

    @Override
    public void save(Paste paste) {
        var entity = pasteMapper.toEntity(paste);
        jdbcTemplate.update(
                """
                        INSERT INTO pastes (
                            id,
                            name,
                            title,
                            visibility,
                            password_hash,
                            created_at,
                            updated_at,
                            expires_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                entity.id(),
                entity.name(),
                entity.title(),
                entity.visibility(),
                entity.passwordHash(),
                entity.createdAt(),
                entity.updatedAt(),
                entity.expiresAt()
        );
        jdbcTemplate.batchUpdate(
                """
                        INSERT INTO paste_files (paste_id, seq, title, language, content)
                        VALUES (?, ?, ?, ?, ?)
                        """,
                entity.files(),
                entity.files().size(),
                (ps, file) -> {
                    ps.setString(1, entity.id());
                    ps.setInt(2, file.seq());
                    ps.setString(3, file.title());
                    ps.setString(4, file.language());
                    ps.setString(5, file.content());
                }
        );
    }

    @Override
    public List<PasteSummary> findPublic(String query, Instant now, int limit) {
        var sql = new StringBuilder("""
                SELECT p.id, p.name, p.title, p.created_at, p.expires_at
                FROM pastes p
                WHERE p.visibility = 'PUBLIC'
                  AND (p.expires_at IS NULL OR p.expires_at > ?)
                """);
        var args = new ArrayList<Object>();
        args.add(now.toEpochMilli());
        if (query != null && !query.isBlank()) {
            var like = "%" + escapeLike(query.toLowerCase(Locale.ROOT)) + "%";
            sql.append("""
                      AND (LOWER(p.name) LIKE ? ESCAPE '\\'
                           OR EXISTS (SELECT 1 FROM paste_files f
                                      WHERE f.paste_id = p.id
                                        AND (LOWER(f.title) LIKE ? ESCAPE '\\' OR LOWER(f.language) LIKE ? ESCAPE '\\')))
                    """);
            args.addAll(List.of(like, like, like));
        }
        sql.append("ORDER BY p.created_at DESC, p.id LIMIT ?");
        args.add(limit);

        var pastes = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new PasteSummary(
                new PasteId(rs.getString("id")),
                new PasteName(rs.getString("name")),
                rs.getString("title"),
                List.of(),
                Instant.ofEpochMilli(rs.getLong("created_at")),
                rs.getObject("expires_at") == null ? null : Instant.ofEpochMilli(rs.getLong("expires_at"))
        ), args.toArray());
        if (pastes.isEmpty()) {
            return pastes;
        }

        var files = findFileSummaries(pastes.stream().map(paste -> paste.id().value()).toList());
        return pastes.stream()
                .map(paste -> new PasteSummary(
                        paste.id(),
                        paste.name(),
                        paste.title(),
                        files.getOrDefault(paste.id().value(), List.of()),
                        paste.createdAt(),
                        paste.expiresAt()
                ))
                .toList();
    }

    private Map<String, List<PasteFileSummary>> findFileSummaries(List<String> pasteIds) {
        var placeholders = String.join(", ", Collections.nCopies(pasteIds.size(), "?"));
        var files = new HashMap<String, List<PasteFileSummary>>();
        jdbcTemplate.query(
                """
                        SELECT paste_id, seq, title, language, OCTET_LENGTH(content) AS size
                        FROM paste_files
                        WHERE paste_id IN (%s)
                        ORDER BY paste_id, seq
                        """.formatted(placeholders),
                rs -> {
                    files.computeIfAbsent(rs.getString("paste_id"), id -> new ArrayList<>())
                            .add(new PasteFileSummary(
                                    rs.getInt("seq"),
                                    rs.getString("title"),
                                    rs.getString("language"),
                                    rs.getLong("size")
                            ));
                },
                pasteIds.toArray()
        );
        return files;
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    @Override
    public int count() {
        return jdbcTemplate.query("SELECT COUNT(*) as cnt FROM pastes", (rs, rn) -> rs.getInt("cnt")).stream().findFirst().orElse(0);
    }
}
