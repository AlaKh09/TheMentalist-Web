package com.example.user_service.services;
import com.example.user_service.entities.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.example.user_service.repository.UserRepository;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor


public class UserService implements iUser {
        private final UserRepository ur;

        @Override
    public User addUser(User user) {return ur.save(user);}

        @Override
    public List<User> getAllUsers(){return ur.findAll();};

        @Override
    public Optional<User> getUserById(Long id){return ur.findById(id);};

        @Override
    public User updateUser(User user){return ur.save(user);}

    @Override
    public void deleteUser(Long id){ur.deleteById(id);}

}
