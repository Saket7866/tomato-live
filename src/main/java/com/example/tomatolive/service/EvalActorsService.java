package com.example.tomatolive.service;

import com.example.tomatolive.dto.EvalActorsRequest;
import com.example.tomatolive.dto.EvalActorsResponse;
import com.example.tomatolive.entity.AppUser;
import com.example.tomatolive.entity.Rider;
import com.example.tomatolive.entity.Role;
import com.example.tomatolive.repository.AppUserRepository;
import com.example.tomatolive.repository.RiderRepository;
import com.example.tomatolive.security.JwtService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class EvalActorsService {

    private final AppUserRepository appUserRepository;
    private final RiderRepository riderRepository;
    private final JwtService jwtService;

    public EvalActorsService(
            AppUserRepository appUserRepository,
            RiderRepository riderRepository,
            JwtService jwtService
    ) {
        this.appUserRepository = appUserRepository;
        this.riderRepository = riderRepository;
        this.jwtService = jwtService;
    }

    @Transactional
    public EvalActorsResponse createActors(EvalActorsRequest request) {


        int riderCount = request.riders() == null ? 0 : request.riders();
        int restaurantCount = request.restaurants() == null ? 0 : request.restaurants();
        int customerCount = request.customers() == null ? 0 : request.customers();
        int capacity = request.riderCapacity() == null ? 2 : request.riderCapacity();

        List<EvalActorsResponse.RiderActor> riders = new ArrayList<>();
        List<EvalActorsResponse.BasicActor> restaurants = new ArrayList<>();
        List<EvalActorsResponse.BasicActor> customers = new ArrayList<>();

             for (int i = 0; i < riderCount; i++) {
            AppUser user = createUser(Role.RIDER, request.near());

            Rider rider = new Rider();
            rider.setId(user.getId());
            rider.setCapacity(capacity);
            rider.setActiveLoad(0);

            riderRepository.save(rider);

            String token = jwtService.issue(
                    user.getId(),
                    Role.RIDER,
                    Duration.ofHours(24)
            );

            riders.add(new EvalActorsResponse.RiderActor(
                    user.getId(), token, capacity
            ));
        }

            for (int i = 0; i < restaurantCount; i++) {
            AppUser user = createUser(Role.RESTAURANT, request.near());

            String token = jwtService.issue(
                    user.getId(),
                    Role.RESTAURANT,
                    Duration.ofHours(24)
            );

            restaurants.add(new EvalActorsResponse.BasicActor(
                    user.getId(), token
            ));
        }

            for (int i = 0; i < customerCount; i++) {
            AppUser user = createUser(Role.CUSTOMER, request.near());

            String token = jwtService.issue(
                    user.getId(),
                    Role.CUSTOMER,
                    Duration.ofHours(24)
            );

            customers.add(new EvalActorsResponse.BasicActor(
                    user.getId(), token
            ));
        }

        return new EvalActorsResponse(riders, restaurants, customers);
    }

    private AppUser createUser(Role role, EvalActorsRequest.Near near) {

        double angle = ThreadLocalRandom.current().nextDouble(0, 2 * Math.PI);
        double distance = ThreadLocalRandom.current().nextDouble(0, 2000);

        double lat = near.lat() + (distance * Math.cos(angle) / 111_000);
        double lng = near.lng() + (distance * Math.sin(angle)
                / (111_000 * Math.cos(Math.toRadians(near.lat()))));

        AppUser user = new AppUser();
        user.setName("Eval " + role.name());
        user.setRole(role);
        user.setLat(lat);
        user.setLng(lng);

        return appUserRepository.save(user);
    }
}
