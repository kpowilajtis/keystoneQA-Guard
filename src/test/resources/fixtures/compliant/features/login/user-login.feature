@api @service_login
Feature: User login

  Registered users sign in to reach their dashboard.

  Scenario: Registered user logs in
    Given a registered user
    When the user logs in
