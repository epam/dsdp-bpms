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

--changeset author:insert process-instances runAlways:true
DELETE FROM act_hi_procinst;
INSERT INTO act_hi_procinst
(   id_,   proc_inst_id_,   proc_def_id_,           start_time_,   state_) VALUES
( 'id1',  'proc_inst_id1', 'proc_def_id', '2023-03-02 18:29:11', 'ACTIVE'),
( 'id2',  'proc_inst_id2', 'proc_def_id', '2023-03-02 18:29:13', 'SUSPENDED'),
( 'id3',  'proc_inst_id3', 'proc_def_id', '2023-03-02 18:29:14', 'INTERNALLY_TERMINATED'),
( 'id4',  'proc_inst_id4', 'proc_def_id', '2023-03-02 18:29:15', 'COMPLETED'),
( 'id5',  'proc_inst_id5', 'proc_def_id', '2023-03-02 18:29:17', 'EXTERNALLY_TERMINATED'),
( 'id6',  'proc_inst_id6', 'proc_def_id', '2023-03-02 18:29:18', 'COMPLETED'),
( 'id7',  'proc_inst_id7', 'proc_def_id', '2023-03-02 18:29:27', 'EXTERNALLY_TERMINATED'),
( 'id8',  'proc_inst_id8', 'proc_def_id', '2023-03-02 18:29:37', 'COMPLETED'),
( 'id9',  'proc_inst_id9', 'proc_def_id', '2023-03-02 18:29:53', 'SUSPENDED');