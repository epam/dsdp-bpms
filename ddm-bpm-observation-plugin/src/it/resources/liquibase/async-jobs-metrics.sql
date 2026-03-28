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

--changeset author:insert incidents runAlways:true
DELETE FROM act_ru_job;
INSERT INTO act_ru_job
(  id_,     type_, retries_) VALUES
('id1', 'message',        1),
('id2',   'timer',        0),
('id3',   'timer',        1),
('id4', 'message',        1),
('id5', 'message',        1);
