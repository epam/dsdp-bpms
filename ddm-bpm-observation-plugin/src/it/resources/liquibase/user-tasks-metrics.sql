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

--changeset author:insert tasks runAlways:true
DELETE FROM act_ru_task;
INSERT INTO act_ru_task
(   id_,   assignee_, suspension_state_) VALUES
( 'id1', 'assignee1',                 1),
( 'id2',        NULL,                 1),
( 'id3', 'assignee3',                 1),
( 'id4',        NULL,                 1),
( 'id5', 'assignee5',                 1),
( 'id6',        NULL,                 1),
( 'id7', 'assignee7',                 1),
( 'id8',        NULL,                 1),
( 'id9', 'assignee9',                 1),
('id10',        NULL,                 2);