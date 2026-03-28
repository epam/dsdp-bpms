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

--changeset author:insert metrics runAlways:true
DELETE FROM act_ru_meter_log;
INSERT INTO act_ru_meter_log
(  id_,                                       name_, value_) VALUES
('id1', 'history-cleanup-removed-process-instances',    578),
('id2', 'history-cleanup-removed-process-instances',    124),
('id3',      'history-cleanup-removed-task-metrics',   2576),
('id4',      'history-cleanup-removed-task-metrics',    216),
('id5',                            'garbage-metric',  12574);