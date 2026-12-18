package com.rednote.domain.${module};

import java.util.Optional;

/**
 * 领域仓储接口（实现类放在 infrastructure/persistence）
 */
public interface ${Entity}Repository {
    Optional<${Entity}> findById(Long id);
    ${Entity} save(${Entity} entity);
}
