package com.zeroone.star.sample.service.impl;

import com.zeroone.star.project.dto.sample.SampleAddDTO;
import com.zeroone.star.project.dto.sample.SampleDTO;
import com.zeroone.star.sample.entity.Sample;
import javax.annotation.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2025-10-17T15:03:52+0800",
    comments = "version: 1.5.3.Final, compiler: Eclipse JDT (IDE) 3.44.0.v20251001-1143, environment: Java 21.0.8 (Eclipse Adoptium)"
)
@Component
public class MsSampleMapperImpl implements MsSampleMapper {

    @Override
    public SampleDTO sampleToSampleDto(Sample entity) {
        if ( entity == null ) {
            return null;
        }

        SampleDTO sampleDTO = new SampleDTO();

        sampleDTO.setAge( entity.getAge() );
        sampleDTO.setName( entity.getName() );
        sampleDTO.setSex( entity.getSex() );
        sampleDTO.setId( entity.getId() );

        return sampleDTO;
    }

    @Override
    public Sample addDtoToSample(SampleAddDTO dto) {
        if ( dto == null ) {
            return null;
        }

        Sample sample = new Sample();

        sample.setAge( dto.getAge() );
        sample.setName( dto.getName() );
        sample.setSex( dto.getSex() );

        return sample;
    }

    @Override
    public Sample sampleDtoToSample(SampleDTO dto) {
        if ( dto == null ) {
            return null;
        }

        Sample sample = new Sample();

        sample.setAge( dto.getAge() );
        sample.setId( dto.getId() );
        sample.setName( dto.getName() );
        sample.setSex( dto.getSex() );

        return sample;
    }
}
