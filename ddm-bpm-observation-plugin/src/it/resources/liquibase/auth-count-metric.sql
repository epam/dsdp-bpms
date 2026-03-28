/*
 * Copyright 2024 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

--liquibase formatted sql

--changeset author:insert authorizations runAlways:true
DELETE FROM act_ru_authorization;
INSERT INTO act_ru_authorization VALUES
-- id_, rev_, type_,       group_id_,   user_id_, resource_type_, resource_id_,     perms_, removal_time_, root_proc_inst_id_
('id1',    1,     1, 'camunda-admin',       NULL,              0,          '*', 2147483647,          NULL,               NULL),
('id2',    2,     2,            NULL, 'user_id2',              1,  'resource2',          1,          NULL,               NULL),
('id3',    3,     3,       'officer',       NULL,              2,  'resource3',          2,          NULL,               NULL),
('id4',    4,     4,            NULL, 'user_id4',              3,  'resource4',          3,          NULL,               NULL);