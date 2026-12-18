package com.rednote.application.${module};

import com.rednote.domain.${module}.${Entity};
import com.rednote.domain.${module}.${Entity}Repository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ${Module}AppService {

    private final ${Entity}Repository repository;

    @Transactional(readOnly = true)
    public ${Entity} getById(Long id) {
        return repository.findById(id).orElseThrow();
    }
}
