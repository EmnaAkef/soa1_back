package com.emna.users.service;

import java.util.List;
import java.util.Optional;

import com.emna.users.entities.Role;
import com.emna.users.entities.User;
import com.emna.users.service.register.RegistrationRequest;

public interface UserService {
	User saveUser(User user);
	User findUserByUsername (String username);
	Role addRole(Role role);
	User addRoleToUser(String username, String rolename);
	
	User registerUser(RegistrationRequest request);
	
	public void sendEmailUser(User u, String code);
	public User validateToken(String code);
	List<User> findAllUsers();
	


}